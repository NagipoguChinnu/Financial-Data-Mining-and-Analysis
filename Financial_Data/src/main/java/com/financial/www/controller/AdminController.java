package com.financial.www.controller;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.financial.www.model.DatasetFile;
import com.financial.www.repository.MLModelResultRepository;
import com.financial.www.service.AdminService;
import com.financial.www.service.DatasetFileService;
import com.financial.www.service.UserService;

import jakarta.servlet.http.HttpServletRequest;

@Controller
public class AdminController {

	@Autowired
	private AdminService adminService;
	
	@Autowired
	private UserService userService;
	
	@Autowired
	private MLModelResultRepository mlModelRepo;
	
	@Autowired
	private DatasetFileService dataSetService;
	
	private final ObjectMapper mapper = new ObjectMapper();
	
	@GetMapping("/admin-login")
    public String showAdminLogin() {
        return "admin/admin-login"; 
    }
	@GetMapping("/admin/login")
    public String adminLogin() {
        return "admin/admin-login"; 
    }
	
	@GetMapping("/admin_login")
    public String adminLogi() {
        return "admin/admin-login"; 
    }
    @PostMapping("/admin/login")
    public String doAdminLogin(@RequestParam String name,
                               @RequestParam String password,
                               RedirectAttributes ra) {
        // TODO: replace with real auth
        if ("admin".equals(name) && "secret".equals(password)) {
            ra.addFlashAttribute("success", "Logged in successfully!");
            return "redirect:/admin/dashboard";
        } else {
            ra.addFlashAttribute("error", "Invalid username or password");
            return "redirect:/admin-login";
        }
    }

	
	@GetMapping("/admin/dashboard")
	public String dashboard(Model model) {
		 model.addAttribute("t_users", userService.getTotalUsers());
	     model.addAttribute("a_users", userService.getAcceptedUsers());
	     model.addAttribute("p_users", userService.getPendingUsers());
		return "admin/index";		
	}
	
	@GetMapping("/admin_dashboard")
	public String dashboar(Model model) {
		 model.addAttribute("t_users", userService.getTotalUsers());
	     model.addAttribute("a_users", userService.getAcceptedUsers());
	     model.addAttribute("p_users", userService.getPendingUsers());
		return "admin/index";		
	}

	@GetMapping("/admin/pending-users")
	public String pendingUsers(Model model) {
		 model.addAttribute("users", userService.getAllPendingUsers());
		return "admin/pending-users";
	}
	
	@GetMapping("/admin/users/pending")
	public String pendingUsersGet(Model model) {
		 model.addAttribute("users", userService.getAllPendingUsers());
		return "admin/pending-users";
	}
	
	@GetMapping("/pending_users")
	public String pendingUser(Model model) {
		 model.addAttribute("users", userService.getAllPendingUsers());
		return "admin/pending-users";
	}
	
	@GetMapping("/admin/users/all")
	public String allUsers(Model model) {
		model.addAttribute("userList", userService.getAllUsers());
		return "admin/all-users";
	}
	
	@GetMapping("/all_users")
	public String allUser(Model model) {
		model.addAttribute("userList", userService.getAllUsers());
		return "admin/all-users";
	}
	
	@GetMapping("/admin/users/manage")
	public String alUser(Model model) {
		model.addAttribute("userList", userService.getAllUsers());
		return "admin/all-users";
	}
	
	
	@GetMapping("/delete_user/{id}")
    public String deleteUser(@PathVariable("id") Long userId) {
        userService.deleteUser(userId);
        return "redirect:/admin/all-users"; // redirect back to table
    }
	
	@GetMapping("/admin/dataset/upload")
	public String uploadDataset(Model model, HttpServletRequest request) {

	    CsrfToken csrfToken = (CsrfToken) request.getAttribute("_csrf");
	    model.addAttribute("_csrf", csrfToken);
	    return "admin/upload-dataset";
	}
	
	@GetMapping("/admin/upload-dataset")
	public String uploadDatasets(Model model, HttpServletRequest request) {

	    CsrfToken csrfToken = (CsrfToken) request.getAttribute("_csrf");
	    model.addAttribute("_csrf", csrfToken);
	    return "admin/upload-dataset";
	}
	
	@GetMapping("/upload_dataset")
	public String uploadData(Model model, HttpServletRequest request) {

	    CsrfToken csrfToken = (CsrfToken) request.getAttribute("_csrf");
	    model.addAttribute("_csrf", csrfToken);
	    return "admin/upload-dataset";
	}
	
	@GetMapping("/admin/view-dataset")
	public String viewDataset(Model model) {
		List<DatasetFile> dataList = adminService.getAllDatasets();
	    model.addAttribute("dataList", dataList);
		return "admin/view-dataset";
	}
	
	@GetMapping("/admin/dataset/view")
	public String viewDatasets(Model model) {
		List<DatasetFile> dataList = adminService.getAllDatasets();
	    model.addAttribute("dataList", dataList);
		return "admin/view-dataset";
	}

	@PostMapping("/admin/database/upload")
	public String uploadData(@RequestParam("file") MultipartFile file,Model model) {
		
		boolean uploadFile=adminService.uploadFile(file);
		if(uploadFile) {
			model.addAttribute("message","File uploaded Successfully: "+file.getOriginalFilename());
			model.addAttribute("success", true);
			
		}
		else {
			model.addAttribute("message", "File uploaded Failed: "+file.getOriginalFilename());
			model.addAttribute("success", false);
		}
		//return "admin/upload-dataset";
		return "admin/upload-dataset"; 
	}
	
	@GetMapping("/admin-dashboard")
    public String getDashboard(Model model) {
        model.addAttribute("t_users", userService.getTotalUsers());
        model.addAttribute("a_users", userService.getAcceptedUsers());
        model.addAttribute("p_users", userService.getPendingUsers());
        return "admin/admin-dashboard";  // your Thymeleaf template
    }
	
	@GetMapping("/admin/users/accept/{userId}")
    public String acceptUser(@PathVariable("userId") Long userId) {
        userService.acceptUser(userId);
        return "redirect:/admin/pending-users"; // Redirect back to pending users page
    }

    // Reject user
    @GetMapping("/admin/users/reject/{userId}")
    public String rejectUser(@PathVariable("userId") Long userId) {
        userService.rejectUser(userId);
        return "redirect:/admin/pending-users"; // Redirect back to pending users page
    }

    @GetMapping("/admin/financial")
    public String algorithmFinance(Model model) {
    	List<DatasetFile> dataList = adminService.getAllDatasets();
	    model.addAttribute("dataList", dataList);
    	return "admin/financial";
    }
    

    @GetMapping("/admin/fraud-detection")
    public String algorithmFinances(Model model) {
    	List<DatasetFile> dataList = adminService.getAllDatasets();
	    model.addAttribute("dataList", dataList);
    	return "admin/financial";
    }
    
    @GetMapping("/admin/graph-analysis")
    public String graph(Model model) throws Exception {
        List<String> algorithms = List.of("NG-RC", "DecisionTree", "RandomForest", "SVM-RBF");
        List<Double> accuracies = new ArrayList<>();

        for (String algo : algorithms) {
            mlModelRepo.findByModelNameIgnoreCase(algo)
                .ifPresentOrElse(
                    result -> accuracies.add(result.getAccuracy()),
                    () -> accuracies.add(0.0)
                );
        }

        ObjectMapper mapper = new ObjectMapper();
        model.addAttribute("algorithmsJson", mapper.writeValueAsString(algorithms));
        model.addAttribute("accuraciesJson", mapper.writeValueAsString(accuracies));
        
        System.out.println("the accuracies are "+accuracies);
        return "admin/graph-analysis";
    }

   

    @GetMapping("/admin/attacks/graph")
    public String graphAdmin(Model model) throws Exception {
        List<String> algorithms = List.of("NG-RC", "DecisionTree", "RandomForest", "SVM-RBF");
        List<Double> accuracies = new ArrayList<>();

        for (String algo : algorithms) {
            mlModelRepo.findByModelNameIgnoreCase(algo)
                .ifPresentOrElse(
                    result -> accuracies.add(result.getAccuracy()),
                    () -> accuracies.add(0.0)
                );
        }

        ObjectMapper mapper = new ObjectMapper();
        model.addAttribute("algorithmsJson", mapper.writeValueAsString(algorithms));
        model.addAttribute("accuraciesJson", mapper.writeValueAsString(accuracies));
        
        System.out.println("the accuracies are "+accuracies);
        return "admin/graph-analysis";
    }


    @GetMapping("/admin/attacks/analysis")
    public String attackAnalysis() {
    	return "admin/attacks-analysis";
    }
    
   
    
    @GetMapping("/attacks_analysis")
    public String attacksAnalys() {
    	return "admin/attacks-analysis";
    }
    
    @GetMapping("/admin/attacks-analysis")
    public String showFinancialAnalysis(@RequestParam(defaultValue = "1") Long id, Model model) throws Exception {
        // Read CSV from DB
        List<Map<String, String>> rows = dataSetService.readCsvFull(id);

        // Initialize totals
        double totalUnitsSold = 0.0;
        double totalGrossSales = 0.0;
        double totalSales = 0.0;
        double totalCogs = 0.0;
        double totalProfit = 0.0;

        int recordCount = 0;

        for (Map<String, String> row : rows) {
            // Trim all keys and values
            Map<String, String> cleanRow = new HashMap<>();
            for (Map.Entry<String, String> entry : row.entrySet()) {
                String key = entry.getKey().trim(); // remove extra spaces in headers
                String value = entry.getValue() != null ? entry.getValue().trim() : "";
                cleanRow.put(key, value);
            }

            try {
                double units = parseDouble(cleanRow.get("Units Sold"));
                double gross = parseDouble(cleanRow.get("Gross Sales"));
                double sales = parseDouble(cleanRow.get("Sales"));
                double cogs = parseDouble(cleanRow.get("COGS"));
                double profit = parseDouble(cleanRow.get("Profit"));

                // Debug print
                System.out.println("Row values: " + units + ", " + gross + ", " + sales + ", " + cogs + ", " + profit);

                totalUnitsSold += units;
                totalGrossSales += gross;
                totalSales += sales;
                totalCogs += cogs;
                totalProfit += profit;
                recordCount++;
            } catch (Exception e) {
                System.err.println("Skipping invalid row: " + row);
            }
        }

        // Prepare labels and values for the chart
        List<String> labels = List.of("Units Sold", "Gross Sales", "Sales", "COGS", "Profit");
        List<Double> values = List.of(totalUnitsSold, totalGrossSales, totalSales, totalCogs, totalProfit);

        ObjectMapper mapper = new ObjectMapper();
        model.addAttribute("labelsJson", mapper.writeValueAsString(labels));
        model.addAttribute("valuesJson", mapper.writeValueAsString(values));
        model.addAttribute("recordCount", recordCount);

        return "admin/attacks-analysis"; // Thymeleaf template
    }

    // Utility to parse values like $1,618.50, ($1,618.50), or Indian-style numbers $3,33,187.50
    private double parseDouble(String value) {
        if (value == null) return 0.0;

        // Remove leading/trailing spaces and quotes
        value = value.trim().replaceAll("^\"|\"$", ""); // removes starting and ending quotes

        // Skip empty or invalid placeholders
        if (value.isEmpty() || value.equals("$-")) return 0.0;

        // Remove $ and all commas (standard + Indian-style)
        value = value.replace("$", "").replaceAll(",", "");

        // Handle negative numbers in parentheses
        if (value.startsWith("(") && value.endsWith(")")) {
            value = "-" + value.substring(1, value.length() - 1);
        }

        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            System.err.println("Failed to parse value: " + value);
            return 0.0;
        }
    }

}
