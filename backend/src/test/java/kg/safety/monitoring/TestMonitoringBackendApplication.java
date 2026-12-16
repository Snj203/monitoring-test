package kg.safety.monitoring;

import org.springframework.boot.SpringApplication;

public class TestMonitoringBackendApplication {

	public static void main(String[] args) {
		SpringApplication.from(MonitoringBackendApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
