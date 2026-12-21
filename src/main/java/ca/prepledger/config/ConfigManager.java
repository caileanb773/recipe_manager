package ca.prepledger.config;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ca.prepledger.constant.Constants;
import ca.prepledger.model.IngredientUnit;

/**
 * Contents: Manages loading and saving of Application Configuration. By default,
 * config files will be saved in %APPDATA%/PrepLedger/settings.cfg.
 * 
 * @author Cailean Bernard
 * @since v0.1.0
 */
public class ConfigManager {

	private final String CONFIG_FILE_NAME = "settings.cfg";
	private final String CONFIG_DIR = Constants.LOCAL_APP_DATA + Constants.PREPLEDGER_DIR;
	private final String WARNING = "// do not modify this file unless you know what you are doing";
	private static final Logger logger = LoggerFactory.getLogger(ConfigManager.class);


	public AppConfig load() throws IOException, FileNotFoundException {
		// If any settings fail to load, these will be the defaults
		AppLanguage language = AppLanguage.ENGLISH;
		RecipeDisplayType recipeDisplayType = RecipeDisplayType.GRID;
		Theme theme = Theme.LIGHT;
		boolean areToolTipsOn = true;
		boolean isAutoBackupOn = true;
		boolean rememberMe = false;
		String email = "";
		IngredientUnit preferredIngredientUnit = IngredientUnit.DECIMAL;

		// edge case for if a dir named "settings.cfg" exists in the config folder
		if (!isValidSettingsPath()) {
			logger.warn("save(): Settings path exists but is a directory.");
			return new AppConfig(
					language,
					recipeDisplayType,
					theme,
					areToolTipsOn,
					isAutoBackupOn,
					rememberMe,
					email,
					preferredIngredientUnit
					);
		}

		// Check if 'settings.cfg' exists
		Path configFilePath = Path.of(CONFIG_DIR + CONFIG_FILE_NAME);

		// this will return true if "settings.cfg" is a dir instead of a file somehow
		if (!Files.exists(configFilePath)) {

			// If 'settings.cfg' doesn't exist, the folder in %APPDATA% might not either
			Path dirPath = Path.of(CONFIG_DIR);

			if (!Files.exists(dirPath)) {
				createDefaultDirectory(dirPath);
			}

			// In either case, early return a default Config
			logger.info("load() failed to find 'settings.cfg', loading default config.");
			return new AppConfig();
		}

		// Read the file
		try (BufferedReader reader = new BufferedReader(
				new FileReader(CONFIG_DIR + CONFIG_FILE_NAME))) {

			String line;

			while ((line = reader.readLine()) != null) {
				if (line.isBlank() || line.startsWith("//")) {
					// Skip comments, blank lines
					continue;
				}

				String[] lineInfo = line.split("=", 2);

				if (lineInfo.length != 2) {
					logger.warn("load(): encountered config line of invalid length.");
					continue;
				}

				String key = lineInfo[0].trim().toLowerCase();
				String value = lineInfo[1].trim().toUpperCase();

				// Unknown keys will just cause this method to fallback to defaults above

				switch (key) {
				case "language":
					try {
						language = AppLanguage.valueOf(value);
					} catch (IllegalArgumentException e) {
						logger.warn("load(): Invalid value for language encountered in settings.cfg");
						language = AppLanguage.ENGLISH;
					}
					break;
				case "recipedisplaytype":
					try {
						recipeDisplayType = RecipeDisplayType.valueOf(value);
					} catch (IllegalArgumentException e) {
						logger.warn("load(): Invalid value for recipe display type encountered in settings.cfg");
						recipeDisplayType = RecipeDisplayType.GRID;
					}
					break;
				case "theme":
					try {
						theme = Theme.valueOf(value);
					} catch (IllegalArgumentException e) {
						logger.warn("load(): Invalid value for theme encountered in settings.cfg");
						theme = Theme.LIGHT;
					}
					break;
				case "aretooltipson":
					areToolTipsOn = Boolean.parseBoolean(value);
					break;
				case "isautobackupon":
					isAutoBackupOn = Boolean.parseBoolean(value);
					break;
				case "rememberme":
					rememberMe = Boolean.parseBoolean(value);
					break;
				case "email":
					email = value;
					break;
				case "ingredientunit":
					try {
						preferredIngredientUnit = IngredientUnit.valueOf(value);
					} catch (IllegalArgumentException e) {
						logger.warn("load(): Invalid value for preferredingredient encountered in settings.cfg");
						preferredIngredientUnit = IngredientUnit.DECIMAL;
					}
					break;
				default:
					logger.warn("load(): Invalid key " + key + " encountered in "
							+ "settings.cfg");
				}
			}
		} catch (FileNotFoundException e) {
			logger.error("load(): ConfigManager could not find settings.cfg during read.");
			throw new FileNotFoundException("Could not find settings.cfg.");
		} catch (IOException e) {
			logger.error("load(): ConfigManager IOException encountered.");
			throw new IOException("IOException encountered while reading settings.cfg");
		}

		return new AppConfig(
				language,
				recipeDisplayType,
				theme,
				areToolTipsOn,
				isAutoBackupOn,
				rememberMe,
				email,
				preferredIngredientUnit);
	}

	public void save(AppConfig config) throws IOException {		
		if (config == null) {
			logger.error("save(): Null configuration passed to saving method, "
					+ "saving default configuration instead.");
			config = new AppConfig();
		}

		// Create config directory if not exists
		Path configPath = Path.of(CONFIG_DIR);

		// edge case for if a dir named "settings.cfg" exists in the config folder
		if (!isValidSettingsPath()) {
			logger.warn("save(): Settings path exists but is a directory.");
			return;
		}

		if (!Files.exists(configPath)) {
			createDefaultDirectory(configPath);
		}

		// Write config to file
		try (BufferedWriter writer = new BufferedWriter(
				new FileWriter(CONFIG_DIR + CONFIG_FILE_NAME))) {

			// Write comment warning users not to fiddle with the config
			writer.write(WARNING);
			writer.newLine();

			// Write settings
			writer.write("language=" + config.getLanguage().toString());
			writer.newLine();
			writer.write("recipedisplaytype=" + config.getRecipeDisplayType().toString());
			writer.newLine();
			writer.write("theme=" + config.getTheme().toString());
			writer.newLine();
			writer.write("aretooltipson=" + String.valueOf(config.areTooltipsOn()));
			writer.newLine();
			writer.write("isautobackupon=" + String.valueOf(config.isAutoBackupOn()));
			writer.newLine();
			writer.write("rememberme=" + String.valueOf(config.isRememberingMe()));
			writer.newLine();
			writer.write("email=" + config.getEmail());
			writer.newLine();
			writer.write("ingredientunit=" + config.getPreferredIngredientUnits().toString());

		} catch (IOException e) {
			throw new IOException("IOException during ConfigManager.save(): {}", e);
		}
	}

	private boolean isValidSettingsPath() {
		Path path = Path.of(CONFIG_DIR + CONFIG_FILE_NAME);

		if (Files.exists(path) && Files.isDirectory(path)) {
			return false;
		}

		return true;
	}

	private void createDefaultDirectory(Path path) throws IOException {
		Files.createDirectories(path);
	}

	public String getConfigPath() {
		return CONFIG_DIR;
	}

	public String getConfigAndFilePath() {
		return CONFIG_DIR + CONFIG_FILE_NAME;
	}

}
