package ca.prepledger.app;

import java.io.IOException;
import java.sql.Time;
import java.time.LocalTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ca.prepledger.config.ApiConfig;
import ca.prepledger.config.AppConfig;
import ca.prepledger.config.ConfigManager;
import ca.prepledger.controller.AppShellController;
import ca.prepledger.controller.LoginController;
import ca.prepledger.controller.RegisterController;
import ca.prepledger.model.Recipe;
import ca.prepledger.navigation.ContextArea;
import ca.prepledger.navigation.NavigationHandler;
import ca.prepledger.service.AutoBackupService;
import ca.prepledger.service.RecipeService;
import ca.prepledger.session.ConnectionManager;
import ca.prepledger.session.ConnectionStatus;
import ca.prepledger.session.SessionHandler;
import ca.prepledger.session.SessionManager;
import ca.prepledger.session.SessionMode;
import ca.prepledger.session.UserSession;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.text.Font;
import javafx.stage.Stage;

/**
 * Contents: Injection point for the application. An instance of the model,
 * the Notification Service, and the view is instantiated, and then a new 
 * Controller is created using the passed model and view.
 * 
 * @author: Cailean Bernard
 * @since v0.1.0
 */
public class Main extends Application implements SessionHandler, NavigationHandler {

	private AppShellController appShellController;
	private ConfigManager cfgManager;
	private AppConfig appCfg;
	private Stage primaryStage;
	private SessionManager sessionManager;
	private UserSession currentSession;
	private Parent root;
	private ConnectionManager connectionManager;
	private static final Logger logger = LoggerFactory.getLogger(Main.class);


	public static void main(String[] args) {
		if (args.length > 0) {
			if (args[0].matches("-development")) {
				ApiConfig.mode = ApiConfig.Mode.DEV;
			}
		}
		launch(args);
	}

	@Override
	public void start(Stage primaryStage) throws Exception {
		this.primaryStage = primaryStage;
		this.sessionManager = new SessionManager();

		// Load fonts
		loadFonts();

		// Get config manager to load the config
		cfgManager = new ConfigManager();
		appCfg = cfgManager.load();

		initializeSession();
	}

	private void initializeSession() throws IOException {
		UserSession savedSession = sessionManager.load();

		if (savedSession != null) {
			currentSession = savedSession;
			
			/* XXX This line is potentially problematic. If the user has a valid
			 * session, we shouldn't just assume they have a valid internet
			 * connection. We could do a small check of the /health endpoint to
			 * see if are connected to the internet/able to reach the backend.*/
			connectionManager = new ConnectionManager(SessionMode.ONLINE);
			connectionManager.connectionStatusProperty().set(ConnectionStatus.CONNECTED);
			startMainApplication();
		} else {
			showLoginScreen(primaryStage);
		}

		finalizeAppShell(primaryStage);
	}

	/**
	 * Perform all functions that need to be performed on shutdown.
	 * 
	 * @since v0.1.1
	 */
	@Override
	public void stop() {

		// Save configuration settings to file
		try {
			cfgManager.save(appCfg);			
		} catch (IOException e) {
			logger.error("stop(): Could not save configuration to settings file.");
		}		

		// Perform backup
		if (appCfg.isAutoBackupOn()) {
			List<Recipe> recipes = RecipeService.getInMemoryRecipeList();

			if (recipes != null && recipes.size() > 0) {
				AutoBackupService.createBackup(recipes);				
			}
		}
	}

	private void loadAppShellController() {
		FXMLLoader loader = new FXMLLoader(
				getClass().getResource("/fxml/AppShell.fxml")
				);

		try {
			root = loader.load();
			appShellController = loader.getController();
		} catch (IOException e) {
			logger.error("loadAppShellController(): IOException caught during controller load: {}", e);
		}
	}

	private void displayAppShellController(Stage primaryStage) throws IOException {
		appShellController.setCurrentSession(currentSession);
		appShellController.populateInitialWindow();

		Scene scene = new Scene(root, 1000, 800);
		scene.getStylesheets().add(
				getClass().getResource("/css/application.css").toExternalForm()
				);

		primaryStage.setScene(scene);
	}
	
	private void injectAppShellDependencies() {
		appShellController.setAppConfig(appCfg);
		appShellController.setSessionHandler(this);
		appShellController.setConnectionManager(connectionManager);
		appShellController.initializeThemeDependencies();
	}

	private void showLoginScreen(Stage primaryStage) throws IOException {
		FXMLLoader loader = new FXMLLoader(
				getClass().getResource("/fxml/userauth/Login.fxml")
				);

		Parent root = loader.load();

		LoginController controller = loader.getController();
		controller.setSessionHandler(this);
		controller.setNavigationHandler(this);
		controller.initializeTextFieldIcons();
		controller.setAppConfig(appCfg);
		controller.setRememberedEmail();
		controller.setPasswordHidden(true);

		Scene scene = new Scene(root, 800, 600);
		scene.getStylesheets().add(
				getClass().getResource("/css/application.css").toExternalForm()
				);

		primaryStage.setScene(scene);
	}

	private void showRegisterScreen(Stage primaryStage) throws IOException {
		FXMLLoader loader = new FXMLLoader(
				getClass().getResource("/fxml/userauth/Register.fxml")
				);

		Parent root = loader.load();

		RegisterController controller = loader.getController();
		controller.setNavigationHandler(this);
		controller.initializeTextFieldIcons();

		Scene scene = new Scene(root, 800, 600);
		scene.getStylesheets().add(
				getClass().getResource("/css/application.css").toExternalForm()
				);

		primaryStage.setScene(scene);
	}

	private void finalizeAppShell(Stage primaryStage) {
		primaryStage.setTitle("PrepLedger");
		Image icon = new Image(getClass().getResourceAsStream("/img/icon/app-icon.png"));
		primaryStage.getIcons().add(icon);
		primaryStage.show();
	}

	private void loadFonts() {
		Font.loadFont(getClass().getResourceAsStream("/font/Inter/static/Inter_18pt-Regular.ttf"), 14);
		Font.loadFont(getClass().getResourceAsStream("/font/Inter/static/Inter_18pt-Medium.ttf"), 14);
		Font.loadFont(getClass().getResourceAsStream("/font/Inter/static/Inter_18pt-SemiBold.ttf"), 14);
		Font.loadFont(getClass().getResourceAsStream("/font/Inter/static/Inter_18pt-Bold.ttf"), 14);
	}

	@Override
	public void navigateTo(ContextArea contextArea) throws IOException {
		switch (contextArea) {
		case LOGIN:
			showLoginScreen(primaryStage);
			break;
		case REGISTER:
			showRegisterScreen(primaryStage);
			break;
		default:
			break;
		}
	}

	@Override
	public void navigateTo(ContextArea contextArea, Recipe recipe) throws IOException {
		return;
	}

	@Override
	public void onLoginSuccess(UserSession session) {
		currentSession = session;

		try {
			// communication with backend succesful, update connection status
			connectionManager = new ConnectionManager(SessionMode.ONLINE);
			connectionManager.connectionStatusProperty().set(ConnectionStatus.CONNECTED);

			// save the user session
			sessionManager.save(session);

			// load & display the main application
			logger.info("Starting in ONLINE mode.");
			startMainApplication();
		} catch (IOException e) {
			logger.error("onLoginSuccess(): Failed to open application after login.", e);
		}
	}

	@Override
	public void onLogout() {
		// Destroy local JWT
		try {
			sessionManager.clear();
		} catch (IOException e) {
			logger.error("onLogout(): Couldn't clear() JWT file from disk: {}", e);
		}

		// Invalidate current session
		currentSession = null;
		connectionManager = null;

		// Navigate to Login.fxml
		try {
			logger.info("User logged out at " + Time.valueOf(LocalTime.now()) + ".");
			navigateTo(ContextArea.LOGIN);
		} catch (IOException e) {
			logger.error("onLogout(): Caught IOException while trying to navigate"
					+ " to LOGIN: {}", e);
		}
	}

	/**
	 * Starts application in offline mode. Invalidates any session tokens that
	 * may have been generated previously and navigates to the main app screen
	 * in offline mode.
	 * 
	 * @since v0.1.3
	 */
	@Override
	public void onStartOfflineMode() {
		// Delete stale JWT
		try {
			sessionManager.clear();
		}  catch (IOException e) {
			logger.error("onStartOfflineMode(): Couldn't clear session.", e);
		}

		// Set conn status to disconnected & nullify current session
		connectionManager = new ConnectionManager(SessionMode.OFFLINE);
		connectionManager.connectionStatusProperty().set(ConnectionStatus.DISCONNECTED);
		currentSession = null;

		// this method will check connectionStatus
		try {
			logger.info("Starting in OFFLINE mode.");
			startMainApplication();
		} catch (IOException e) {
			logger.error("onStartOfflineMode(): Failed to open application after "
					+ "starting in offline mode.", e);
		}
	}
	
	private void initializeAppShellController() {
		injectAppShellDependencies();
		appShellController.initializeRecipeService();
		appShellController.setConnectionStatus(connectionManager.connectionStatusProperty());
	}

	public void startMainApplication() throws IOException {
		loadAppShellController();
		initializeAppShellController();
		displayAppShellController(primaryStage);
		appShellController.applyTheme(appCfg.getTheme());
	}

}
