package in.ac.iith.kgbuilder.utils;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AsynchronousFileWriter extends Thread {

	private final LinkedList<String> logsList;

	private final ReentrantLock lock;

	private final Condition nonEmptyLogs;

	private final BufferedWriter fileWriter;

	private final Logger logger;

	public AsynchronousFileWriter(Path outputFilePath) throws IOException {
		Files.createDirectories(outputFilePath.getParent());
		if (!Files.exists(outputFilePath)) {
			Files.createFile(outputFilePath);
		}
		this.logsList = new LinkedList<>();
		this.lock = new ReentrantLock();
		this.nonEmptyLogs = lock.newCondition();
		this.fileWriter = new BufferedWriter(new FileWriter(outputFilePath.toFile()));
		this.logger = LoggerFactory.getLogger(this.getClass());
	}

	public void write(String message) {
		lock.lock();
		try {
			logsList.add(message);
			nonEmptyLogs.signal();

		} finally {
			lock.unlock();
		}
	}

	public void write(List<String> messages) {
		lock.lock();
		try {
			logsList.addAll(messages);
			nonEmptyLogs.signal();

		} finally {
			lock.unlock();
		}
	}

	@Override
	public void run() {
		while (true) {
			lock.lock();
			String message;
			try {
				while (logsList.isEmpty()) {
					nonEmptyLogs.await();
				}
				message = logsList.removeLast();
			} catch (InterruptedException e) {
				logger.error("Cannot write debug logs to file", e);
				break;
			} finally {
				lock.unlock();
			}
			try {
				fileWriter.write(message);
			} catch (Exception e) {
				logger.error("Cannot write debug logs to file", e);
				break;
			}
		}
	}

	public void close() throws IOException {
		fileWriter.close();
	}
}
