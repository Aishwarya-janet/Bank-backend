package com.bank.bank_backend;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

import com.bank.bank_backend.config.AppProperties;
import com.bank.bank_backend.entity.Branch;
import com.bank.bank_backend.repository.BranchRepository;

@SpringBootApplication
@EnableConfigurationProperties(AppProperties.class)
public class BankBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(BankBackendApplication.class, args);
	}

	@Bean
	CommandLineRunner seedBranch(BranchRepository branchRepository) {
		return args -> {
			if (branchRepository.count() == 0) {
				Branch branch = new Branch();
				branch.setBranchCode("BR001");
				branch.setBranchName("Main Branch");
				branch.setIfscCode("TRBK0000001");
				branch.setCity("Chennai");
				branch.setState("Tamil Nadu");
				branch.setAddress("Main Road, Chennai");
				branch.setPhone("04422223333");
				branchRepository.save(branch);
			}
		};
	}

}