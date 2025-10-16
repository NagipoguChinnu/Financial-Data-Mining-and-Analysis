package com.financial.www.controller;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.multipart.MultipartFile;

import com.financial.www.model.User;
import com.financial.www.repository.UserRepository;
import com.financial.www.service.DatasetFileService;
import com.financial.www.service.EmailService;
import com.financial.www.service.UserService;

import jakarta.servlet.ServletRequest;
import jakarta.servlet.http.HttpSession;

@Controller
public class UserController {

	@Autowired
	private UserService userService;
	
	@Autowired
	private UserRepository userRepository;
	
	@Autowired
	private DatasetFileService datasetFileService;
	
	@Autowired
	private EmailService emailService;
	
	private boolean modelLoaded = false; // to ensure training happens only once


	
	@GetMapping("/user/login")
	public String login(Model model,ServletRequest request) {
		CsrfToken csrfToken = (CsrfToken) request.getAttribute("_csrf");
	    model.addAttribute("_csrf", csrfToken);
	 //   model.addAttribute("msg", new Message(""));
		return "user/user-login";
	}
	
	@GetMapping("/user-login")
	public String userLogin(Model model,ServletRequest request) {
		CsrfToken csrfToken = (CsrfToken) request.getAttribute("_csrf");
	    model.addAttribute("_csrf", csrfToken);
	 //   model.addAttribute("msg", new Message(""));
		return "user/user-login";
	}
	
	@GetMapping("/user-register")
	public String register(Model model,ServletRequest request) {
		CsrfToken csrfToken = (CsrfToken) request.getAttribute("_csrf");
	    model.addAttribute("_csrf", csrfToken);
	    model.addAttribute("user", new User());
		return "user/user-register";
	}
	

	@PostMapping("/userregister")
	public String userRegister(@ModelAttribute("user") User user, Model model) {
	    try {
	        if (user.getUserFileUpload() != null && !user.getUserFileUpload().isEmpty()) {
	            user.setUserFile(user.getUserFileUpload().getBytes());
	        }
	    } catch (IOException e) {
	        model.addAttribute("message", "File upload failed!");
	        model.addAttribute("messageType", "ERROR");
	        return "user/user-register";
	    }

	    boolean value = userService.userRegister(user);

	    if (value) {
	        model.addAttribute("message", "Registration Successful! Wait for Admin Approval");
	        model.addAttribute("messageType", "SUCCESS");
	    } else {
	        model.addAttribute("message", "Registration Failed! Try again later");
	        model.addAttribute("messageType", "ERROR");
	    }

	    return "user/user-register";
	}


	@GetMapping("/user/register")
	public String registerUser(Model model,ServletRequest request) {
		CsrfToken csrfToken = (CsrfToken) request.getAttribute("_csrf");
	    model.addAttribute("_csrf", csrfToken);
	    model.addAttribute("user", new User());
		return "user/user-register";
	}
	
	@PostMapping("/user-login")
	public String loginUser(@RequestParam("email") String email,
	                        @RequestParam("password") String password,
	                        Model model,
	                        HttpSession session) {
	    User user = userService.findUser(email);

	    if (user == null || !user.getPassword().equals(password)) {
	        model.addAttribute("swalMessage", "Invalid email or password");
	        model.addAttribute("swalType", "error");
	        return "user/user-login"; 
	    }

	    if (!"ACCEPTED".equalsIgnoreCase(user.getStatus())) {
	        model.addAttribute("swalMessage", "Please wait for admin approval before login");
	        model.addAttribute("swalType", "warning");
	        return "user/user-login";
	    }

	    // Successful login
	    session.setAttribute("loggedInUser", user);
	    session.setAttribute("loggedInUserEmail", user.getEmail());

	    return "user/user-dashboard";
	}
	
	

	@GetMapping("/user_profile")
	public String showUserProfile(Model model, 
	                              @SessionAttribute(name = "loggedInUserEmail", required = false) String email) {

	    if (email == null) {
	        // No user email in session, redirect to login
	        return "redirect:/user/login";
	    }

	    Optional<User> optionalUser = userRepository.findByEmail(email);
	    if (optionalUser.isEmpty()) {
	        // User not found, redirect to login or show error
	        return "redirect:/user/login?error";
	    }

	    User user = optionalUser.get(); // unwrap Optional
	    model.addAttribute("user", user);

	    // Prepare Base64 image string safely
	    String profileImage = null;
	    if (user.getUserFile() != null && user.getUserFile().length > 0) {
	        profileImage = "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(user.getUserFile());
	    }
	    model.addAttribute("profileImage", profileImage);

	    model.addAttribute("messages", new ArrayList<>()); // safe default
	    return "user/user-profile";
	}



	@PostMapping("/user/profile")
	public String updateUserProfile(
	        @RequestParam("phone") Long phone,
	        @RequestParam("address") String address,
	        @RequestParam("password") String password,
	        @RequestParam(value = "userFileUpload", required = false) MultipartFile userFileUpload,
	        HttpSession session,
	        Model model) {

	    // 1️⃣ Get user email from session
	    User loggedInUser = (User) session.getAttribute("loggedInUser");
	    if (loggedInUser == null) {
	        model.addAttribute("messages", List.of(
	                Map.of("type", "warning", "text", "Session expired. Please log in again.")
	        ));
	        return "user/user-login";
	    }

	    // 2️⃣ Fetch fresh user from DB
	    Optional<User> optionalUser = userRepository.findById(loggedInUser.getId());
	    if (optionalUser.isEmpty()) {
	        model.addAttribute("messages", List.of(
	                Map.of("type", "error", "text", "User not found in database.")
	        ));
	        return "user/user-profile";
	    }

	    User user = optionalUser.get();

	    try {
	        // 3️⃣ Update fields
	        user.setPhone(phone);
	        user.setAddress(address);
	        user.setPassword(password);

	        if (userFileUpload != null && !userFileUpload.isEmpty()) {
	            user.setUserFile(userFileUpload.getBytes());
	        }

	        // 4️⃣ Save to DB
	        userRepository.save(user);

	        // 5️⃣ Update session
	        session.setAttribute("loggedInUser", user);

	        // 6️⃣ Add success message
	        model.addAttribute("messages", List.of(
	                Map.of("type", "success", "text", "Profile updated successfully!")
	        ));

	    } catch (IOException e) {
	        e.printStackTrace();
	        model.addAttribute("messages", List.of(
	                Map.of("type", "error", "text", "Error while uploading profile image.")
	        ));
	    } catch (Exception e) {
	        e.printStackTrace();
	        model.addAttribute("messages", List.of(
	                Map.of("type", "error", "text", "Something went wrong while updating profile.")
	        ));
	    }

	    // 7️⃣ Add updated user and image for Thymeleaf
	    model.addAttribute("user", user);
	    String profileImage = null;
	    if (user.getUserFile() != null && user.getUserFile().length > 0) {
	        profileImage = "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(user.getUserFile());
	    }
	    model.addAttribute("profileImage", profileImage);

	    return "user/user-profile";
	}

	@GetMapping("/logout")
	public String logout(Model model, HttpSession session) {
		session.removeAttribute("loggedInUserEmail");
		return "user/user-login";
	}
	@GetMapping("/log_out")
	public String userLogout(Model model, HttpSession session) {
		session.removeAttribute("loggedInUserEmail");
		return "user/user-login";
	}
	@GetMapping("/user_predict")
	public String userPredict(Model model) {
	    // Fetch a default dataset (e.g., the first one)
		model.addAttribute("datasetId", 1L);
	    return "user/cyber-security";
	}
	 @PostMapping("/user/predict")
	    public String predictProfit(@RequestParam Map<String, String> params, Model model) {
	        try {
	            // Train the model only once
	            if (!modelLoaded) {
	                datasetFileService.loadTrainedModelSafe(1L);
	                modelLoaded = true;
	            }

	            // Predict using form inputs
	            double predictedProfit = datasetFileService.predictProfitFromForm(params);

	            // Format and add to model
	            model.addAttribute("prediction", "$" + String.format("%.2f", predictedProfit));
	            String userEmail = params.get("email"); // make sure your form has input name="email"
	            if (userEmail != null && !userEmail.isEmpty()) {
	                emailService.sendPredictionEmail(userEmail, predictedProfit);
	                model.addAttribute("emailSent", "Prediction sent to: " + userEmail);
	            }

	        } catch (Exception e) {
	            e.printStackTrace();
	            model.addAttribute("error", "Error in prediction: " + e.getMessage());
	        }

	        return "user/cyber-security"; // render same page
	    }
}
