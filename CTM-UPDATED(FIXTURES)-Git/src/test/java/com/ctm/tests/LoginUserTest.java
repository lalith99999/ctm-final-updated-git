package com.ctm.tests;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;

public class LoginUserTest {
    public static void main(String[] args) throws InterruptedException {
        System.setProperty("webdriver.chrome.driver", "C:\\chromedriver\\chromedriver.exe");
        WebDriver driver = new ChromeDriver();

        driver.manage().window().maximize();

        // Login as Viewer/User
        driver.get("http://localhost:9095/CTM-WEB/");
        Thread.sleep(5000);

        WebElement usernameViewer = driver.findElement(By.id("username"));
        WebElement passwordViewer = driver.findElement(By.id("password"));
        WebElement loginViewerBtn = driver.findElement(By.xpath("/html/body/div/form/button[1]"));

        usernameViewer.sendKeys("virat");
        passwordViewer.sendKeys("Virat@9678");
        loginViewerBtn.click();

        Thread.sleep(3000);
        driver.quit();
    }
}
