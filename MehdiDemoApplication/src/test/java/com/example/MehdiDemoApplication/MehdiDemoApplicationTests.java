package com.example.MehdiDemoApplication;

import com.example.MehdiDemoApplication.service.AiImageService;
import com.example.MehdiDemoApplication.service.MockAiImageService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;

@SpringBootTest(properties = "app.ai.provider=mock")
class MehdiDemoApplicationTests {

	@Autowired
	private AiImageService aiImageService;

	@Test
	void contextLoads() {
		assertInstanceOf(MockAiImageService.class, aiImageService);
	}

}
