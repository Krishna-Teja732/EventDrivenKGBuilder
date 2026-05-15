package in.ac.iith.kgbuilder.utils;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Semaphore;

import org.jctools.queues.MpscLinkedQueue;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AsynchronousFileWriter extends Thread {

	private final MpscLinkedQueue<String> logsList = new MpscLinkedQueue<>();

	private final Semaphore numberOfLogs = new Semaphore(0, true);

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
		logsList.add(message);
		numberOfLogs.release();
	}

	@Override
	public void run() {
		while (true) {
			try {
				numberOfLogs.acquire();
				String message = logsList.poll();
				fileWriter.write(message);
			} catch (InterruptedException e) {
				logger.error("Stopping Log writer thread", e);
				break;
			} catch (IOException e) {
				logger.error("Cannot write debug logs", e);
				break;
			} catch (Exception e) {
				logger.error("Uncaugth exception in log writer", e);
				break;
			}
		}
	}

	public void close() throws IOException {
		fileWriter.close();
	}
}
