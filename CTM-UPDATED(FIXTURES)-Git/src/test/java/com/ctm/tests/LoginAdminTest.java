package com.ctm.tests;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;

public class LoginAdminTest {
    public static void main(String[] args) throws InterruptedException {
        System.setProperty("webdriver.chrome.driver", "C:\\chromedriver\\chromedriver.exe");
        WebDriver driver = new ChromeDriver();

        driver.manage().window().maximize();

        // Login as Admin/Scorer
        driver.get("http://localhost:9095/CTM-WEB/index.jsp");
        Thread.sleep(5000);

        WebElement usernameAdmin = driver.findElement(By.id("username"));
        WebElement passwordAdmin = driver.findElement(By.id("password"));
        WebElement loginAdminBtn = driver.findElement(By.xpath("/html/body/div/form/button[2]"));

        usernameAdmin.sendKeys("scorer1");
        passwordAdmin.sendKeys("Admin@123");
        loginAdminBtn.click();

        Thread.sleep(3000);
        driver.quit();
    }
}
