package in.ac.iith.kgbuilder.utils;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Semaphore;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;
import org.jctools.queues.atomic.MpscLinkedAtomicQueue;

public class AsynchronousFileWriter extends Thread {

	private final MpscLinkedAtomicQueue<String> logsList = new MpscLinkedAtomicQueue<>();

	private final Semaphore logCount = new Semaphore(0);

	private final Logger logger = LogManager.getLogger(this.getClass());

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
		logsList.offer(message);
		logCount.release();
	}

	@Override
	public void run() {
		while (true) {
			try {
				logCount.acquire();
				String message = logsList.poll();
				fileWriter.write(message);
			} catch (InterruptedException e) {
				logger.error("Cannot write debug logs to file", e);
				break;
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
