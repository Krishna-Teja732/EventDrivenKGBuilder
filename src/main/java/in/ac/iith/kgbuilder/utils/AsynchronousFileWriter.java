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

	private final LinkedList<String> logsList = new LinkedList<>();

	private final ReentrantLock lock = new ReentrantLock();

	private final Condition nonEmptyLogs = this.lock.newCondition();

	private final Logger logger = LoggerFactory.getLogger(this.getClass());

	private boolean fileExists = true;

	private final BufferedWriter fileWriter;

	public AsynchronousFileWriter(Path outputFilePath, boolean append) throws IOException {
		super("logwriter-thread");
		Files.createDirectories(outputFilePath.getParent());
		if (!Files.exists(outputFilePath)) {
			fileExists = false;
			Files.createFile(outputFilePath);
		}
		this.fileWriter = new BufferedWriter(new FileWriter(outputFilePath.toFile(), append));
	}

	public boolean fileExists() {
		return this.fileExists;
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
