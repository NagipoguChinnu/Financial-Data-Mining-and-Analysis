package com.financial.www.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.financial.www.model.User;
import com.financial.www.repository.UserRepository;

@Service
public class UserService {

	@Autowired
	private UserRepository userRepo;
	
	public boolean userRegister(User user) {	
		try {
			userRepo.save(user);
			return true;
		}catch(Exception e) {
			e.printStackTrace();
			return false;
		}
	}
	public long getTotalUsers() {
        return userRepo.countTotalUsers();
    }

    public long getAcceptedUsers() {
        return userRepo.countByStatus("ACCEPTED");
    }

    public long getPendingUsers() {
        return userRepo.countByStatus("PENDING");
    }
    
    public List<User> getAllPendingUsers() {
        return userRepo.findByStatus("PENDING");
    }
    
    public boolean acceptUser(Long userId) {
        User user = userRepo.findById(userId).orElse(null);
        if (user != null) {
            user.setStatus("ACCEPTED");
            userRepo.save(user);
            return true;
        }
        return false;
    }

    // Reject user: change status to REJECTED
    public boolean rejectUser(Long userId) {
        User user = userRepo.findById(userId).orElse(null);
        if (user != null) {
            user.setStatus("REJECTED");
            userRepo.save(user);
            return true;
        }
        return false;
    }
    
 // Get all users
    public List<User> getAllUsers() {
        return userRepo.findAll();
    }
    
    public boolean deleteUser(Long userId) {
        if (userRepo.existsById(userId)) {
            userRepo.deleteById(userId);
            return true;
        }
        return false;
    }
    
    public User findUser(String email) {
        return userRepo.findByEmail(email).orElse(null);
    }
 	
    public void updateUser(User user) {
        userRepo.save(user);
    }

}
