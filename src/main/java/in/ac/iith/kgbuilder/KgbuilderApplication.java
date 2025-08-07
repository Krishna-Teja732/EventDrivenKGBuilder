package in.ac.iith.kgbuilder;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationContext;

@SpringBootApplication
public class KgbuilderApplication {

	public static void main(String[] args) {
		ApplicationContext context = SpringApplication.run(KgbuilderApplication.class, args);
	}

}
