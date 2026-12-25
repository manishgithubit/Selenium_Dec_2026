
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class DataExcel {

	private static final String LOGIN_URL =
			"https://practicetestautomation.com/practice-test-login/";

	public static void main(String[] args) throws IOException {
		List<LoginCase> loginCases = loadLoginCases();
		for (LoginCase loginCase : loginCases) {
			verifyLogin(loginCase);
		}
	}

	private static List<LoginCase> loadLoginCases() throws IOException {
		Path filePath = Path.of(System.getProperty("user.dir"), "TestData.xlsx");
		if (!Files.isRegularFile(filePath)) {
			throw new IOException("TestData.xlsx was not found at " + filePath);
		}

		try (FileInputStream fis = new FileInputStream(filePath.toFile());
			 XSSFWorkbook workbook = new XSSFWorkbook(fis)) {
			XSSFSheet sheet = workbook.getSheet("Creds");
			if (sheet == null) {
				throw new IOException("The 'Creds' sheet was not found in " + filePath);
			}

			List<LoginCase> loginCases = new ArrayList<>();
			for (int i = 1; i <= sheet.getLastRowNum(); i++) {
				loginCases.add(new LoginCase(
						sheet.getRow(i).getCell(0).getStringCellValue(),
						sheet.getRow(i).getCell(1).getStringCellValue(),
						sheet.getRow(i).getCell(2).getStringCellValue()));
			}
			return loginCases;
		}
	}

	private static void verifyLogin(LoginCase loginCase) {
		WebDriver driver = new ChromeDriver();
		WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));

		try {
			driver.manage().window().maximize();
			driver.get(LOGIN_URL);

			driver.findElement(By.id("username")).sendKeys(loginCase.username());
			driver.findElement(By.id("password")).sendKeys(loginCase.password());
			driver.findElement(By.id("submit")).click();

			if (loginCase.expectedOutput().contains("Log out")) {
				wait.until(ExpectedConditions.visibilityOfElementLocated(By.linkText("Log out")));
				System.out.println("Test result: Login passed for " + loginCase.username());
				driver.findElement(By.linkText("Log out")).click();
			} else {
				wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("error")));
				String errorMessage = driver.findElement(By.id("error")).getText();

				String expectedError;
				if (loginCase.expectedOutput().contains("Your username is invalid")) {
					expectedError = "Your username is invalid!";
				} else if (loginCase.expectedOutput().contains("Your password is invalid")) {
					expectedError = "Your password is invalid!";
				} else {
					throw new IllegalArgumentException(
							"Unrecognized expected output: " + loginCase.expectedOutput());
				}
				if (!errorMessage.equals(expectedError)) {
					throw new IllegalStateException("Expected '" + expectedError
							+ "' but got '" + errorMessage + "' for " + loginCase.username());
				}
				System.out.println("Test result: Login failed as expected for "
						+ loginCase.username() + " (" + errorMessage + ")");
			}
		} finally {
			driver.quit();
		}
	}

	private record LoginCase(String username, String password, String expectedOutput) {
	}
}
