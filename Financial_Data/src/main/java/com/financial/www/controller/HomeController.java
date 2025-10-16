package com.financial.www.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

	@GetMapping("/")
	public String home() {
		return "user/index";
	}
	
	@GetMapping("/index")
	public String homePage() {
		return "user/index.html";
	}
	
	@GetMapping("/about")
	public String about() {
		return "user/about.html";
	}
	
	@GetMapping("/contact")
	public String contact() {
		return "user/contact";
	}
}
