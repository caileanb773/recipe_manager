package ca.prepledger.controller;

import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.Time;
import java.time.LocalTime;

import org.controlsfx.control.textfield.CustomPasswordField;
import org.controlsfx.control.textfield.CustomTextField;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ca.prepledger.config.AppConfig;
import ca.prepledger.config.Configurable;
import ca.prepledger.exception.AuthException;
import ca.prepledger.navigation.ContextArea;
import ca.prepledger.navigation.Navigable;
import ca.prepledger.navigation.NavigationHandler;
import ca.prepledger.service.AuthService;
import ca.prepledger.session.SessionHandler;
import ca.prepledger.session.UserSession;
import ca.prepledger.util.PrepLedgerDialog;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

/**
 * Controller class which handles input from the view and delegates actions.
 * 
 * @author Cailean Bernard
 * @since v0.1.0
 */
public class LoginController implements Navigable, Configurable {

	@FXML private CustomTextField emailAddress;
	@FXML private CustomPasswordField password;
	@FXML private CustomTextField revealedPassword;
	@FXML private CheckBox rememberMe;
	@FXML private CheckBox revealPassword;
	@FXML private Button forgotPassword;
	@FXML private Button signIn;
	@FXML private Button startInOfflineMode;
	@FXML private Button createAccount;
	@FXML private ImageView emailIcon;
	@FXML private ImageView passwordIcon;
	@FXML private ImageView revealedPasswordIcon;

	private AuthService auth;
	private NavigationHandler navigationHandler;
	private SessionHandler sessionHandler;
	private AppConfig appConfig;
	private static final Logger logger = LoggerFactory.getLogger(LoginController.class);


	@FXML
	private void initialize() {
		auth = new AuthService();
	}

	public void initializeTextFieldIcons() {
		emailIcon = new ImageView(
				new Image(getClass().getResourceAsStream(
						"/img/icon/scaled/other/email.png")));
		passwordIcon = new ImageView(
				new Image(getClass().getResourceAsStream(
						"/img/icon/scaled/other/password.png")));
		revealedPasswordIcon = new ImageView(
				new Image(getClass().getResourceAsStream(
						"/img/icon/scaled/other/visible.png")));

		emailAddress.setLeft(emailIcon);
		password.setLeft(passwordIcon);
		revealedPassword.setLeft(revealedPasswordIcon);

		password.textProperty().bindBidirectional(revealedPassword.textProperty());
	}

	/**
	 * If appconfig was last saved with rememberme = true, then set the value of
	 * the email field to whatever the saved email is that was loaded from the 
	 * config file.
	 */
	public void setRememberedEmail() {
		if (appConfig.isRememberingMe()) {
			String email = appConfig.getEmail();

			if (email != null) {
				emailAddress.setText(email.toLowerCase());
				rememberMe.setSelected(true);
			}
		}
	}

	/**
	 * Sets the password to be either hidden or not hidden.
	 */
	@FXML
	public void onRevealPasswordChecked() {
		setPasswordHidden(!revealPassword.isSelected());
	}

	/**
	 * Handles the "Reveal Password" logic & is controlled by the revealPassword 
	 * checkbox. Sets the unneeded password field to be not visible & not managed, 
	 * and sets the needed password field to be visible and managed.
	 */
	public void setPasswordHidden(boolean isHidden) {		
		password.setVisible(isHidden);
		password.setManaged(isHidden);
		revealedPassword.setVisible(!isHidden);
		revealedPassword.setManaged(!isHidden);
	}

	@FXML
	private void onForgotPasswordBtnClicked() {
		String email = emailAddress.getText().trim();

		// parse input
		if (email.isBlank()) {
			PrepLedgerDialog.showForgotPasswordDialog("Please enter an email.");
			return;
		} else if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
			PrepLedgerDialog.showForgotPasswordDialog("Please enter a valid email.");
			return;
		}

		// open prepledger.ca/forgot-password.html passing the email
		try {
			String url = "https://prepledger.ca/forgot-password.html?email="
					+ URLEncoder.encode(email, StandardCharsets.UTF_8);

			Desktop.getDesktop().browse(URI.create(url));
		} catch (IOException e) {
			// Show an error if the browser couldn't be opened.
		}
	}

	@FXML
	private void onSignInBtnClicked() {
		attemptLogin();
	}

	private void attemptLogin() {
		String email = emailAddress.getText().trim();
		String enteredPassword = password.getText();

		// Fail on empty email/password
		if (email.isBlank() || enteredPassword.isBlank()) {
			if (email.isBlank()) {
				PrepLedgerDialog.showLoginError("Please enter an email.");
			} else {
				PrepLedgerDialog.showLoginError("Please enter a password.");
			}
			return;
		}

		// Fail on invalid email
		if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
			PrepLedgerDialog.showLoginError("Please enter a valid email.");
			return;
		}

		signIn.setText("Signing in...");
		signIn.setDisable(true);

		Task<UserSession> loginTask = new Task<>() {
			@Override
			protected UserSession call() throws Exception {
				return auth.login(email, enteredPassword);
			}
		};

		loginTask.setOnSucceeded(event -> {
			UserSession session = loginTask.getValue();

			signIn.setText("Sign In");
			signIn.setDisable(false);

			if (session != null) {
				logger.info("Logged in as {} at {}",
						session.getEmail(),
						Time.valueOf(LocalTime.now()));

				// Handle email remembering here
				if (rememberMe.isSelected()) {
					appConfig.setRememberMe(true);
					appConfig.setEmail(email);
				}

				// Dispose this window and open PrepLedger
				sessionHandler.onLoginSuccess(session);

			} else {
				PrepLedgerDialog.showLoginError("Invalid credentials.");
			}
		});


		loginTask.setOnFailed(event -> {
			signIn.setText("Sign In");
			signIn.setDisable(false);

			Throwable exception = loginTask.getException();

			if (exception instanceof AuthException e) {

				if (e.getCode().equals("PENDING_VERIFICATION")) {
					if (PrepLedgerDialog.showVerificationRequired()) {

						signIn.setText("Sending email...");
						signIn.setDisable(true);

						Task<Void> resendTask = new Task<>() {
							@Override
							protected Void call() throws Exception {
								auth.resendVerification(email);
								return null;
							}
						};

						resendTask.setOnSucceeded(resendEvent -> {
							signIn.setText("Sign In");
							signIn.setDisable(false);

							PrepLedgerDialog.showGenericInfo(
									"A new verification email has been sent. "
											+ "Please check your inbox."
									);
						});

						resendTask.setOnFailed(resendEvent -> {
							signIn.setText("Sign In");
							signIn.setDisable(false);

							PrepLedgerDialog.showLoginError(
									"Unable to resend verification email. "
											+ "Please try again later."
									);
						});

						Thread resendThread = new Thread(
								resendTask, "verification-resend");
						resendThread.setDaemon(true);
						resendThread.start();
					}
				}

			} else if (exception instanceof IOException
					|| exception instanceof InterruptedException) {
				PrepLedgerDialog.showLoginError(exception.getMessage());
			}
		});


		Thread thread = new Thread(loginTask, "login-task");
		thread.setDaemon(true);
		thread.start();
	}


	@FXML
	private void onStartInOfflineModeBtnClicked() {
		sessionHandler.onStartOfflineMode();
	}

	@FXML
	private void onCreateAccountBtnClicked() {
		showRegisterScreen();
	}

	private void showRegisterScreen() {
		try {
			navigationHandler.navigateTo(ContextArea.REGISTER);
		} catch (IOException e) {
			logger.error("onCreateAccountBtnClicked(): IOException encountered {}", e);
		}
	}

	@Override
	public void setNavigationHandler(NavigationHandler navigationHandler) {
		this.navigationHandler = navigationHandler;		
	}

	public void setSessionHandler(SessionHandler sessionHandler) {
		this.sessionHandler = sessionHandler;
	}

	@Override
	public void setAppConfig(AppConfig appConfig) {
		this.appConfig = appConfig;
	}

}
