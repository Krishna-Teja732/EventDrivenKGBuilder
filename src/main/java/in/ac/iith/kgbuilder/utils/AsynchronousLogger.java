package in.ac.iith.kgbuilder.utils;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;
import org.jctools.queues.varhandle.MpscBlockingConsumerVarHandleArrayQueue;

public class AsynchronousLogger extends Thread {

	private final MpscBlockingConsumerVarHandleArrayQueue<String> logsList = new MpscBlockingConsumerVarHandleArrayQueue<>(
			4096);

	private final Logger logger = LogManager.getLogger(this.getClass());

	private final BufferedWriter fileWriter;

	private final boolean enabled;

	public AsynchronousLogger(boolean enabled, Path outputFilePath, String header, boolean append)
			throws IOException {
		super("logwriter-thread");

		this.enabled = enabled;

		boolean fileExists = true;
		Files.createDirectories(outputFilePath.getParent());
		if (!Files.exists(outputFilePath)) {
			fileExists = false;
			Files.createFile(outputFilePath);
		}

		this.fileWriter = new BufferedWriter(new FileWriter(outputFilePath.toFile(), append));
		if (!fileExists) {
			this.write(header);
		}

		if (this.enabled) {
			this.start();
		}
	}

	public void write(String message) {
		if (enabled) {
			logsList.offer(message);
		}
	}

	@Override
	public void run() {
		while (true) {
			try {
				String message = logsList.take();
				fileWriter.write(message);
			} catch (Exception e) {
				logger.error("Cannot write debug logs to file: ", e);
				break;
			}
		}
	}

	public void close() throws IOException {
		if (!logsList.isEmpty()) {
			logger.info("Flushing Logs");
		}
		while (!logsList.isEmpty()) {
		}
		fileWriter.close();
	}
}
