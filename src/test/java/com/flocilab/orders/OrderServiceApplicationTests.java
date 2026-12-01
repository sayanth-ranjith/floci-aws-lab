package com.flocilab.orders;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// Bucket creation is turned off so the context starts without Floci running.
@SpringBootTest(properties = "aws.s3.create-buckets-on-startup=false")
class OrderServiceApplicationTests {

	@Test
	void contextLoads() {
	}

}
