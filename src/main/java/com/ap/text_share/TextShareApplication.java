package com.ap.text_share;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootApplication
@RestController
public class TextShareApplication {

	public static void main(String[] args) {
		SpringApplication.run(TextShareApplication.class, args);
	}

	@GetMapping("/health")
	public String test(){
		return "200 : OK";
	}
}
