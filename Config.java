package pl.simplecheat;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Zapis i odczyt listy wlaczonych modulow (plik w folderze config). */
public final class Config {

	private Config() {
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("axeor-client.properties");
	}

	public static void save() {
		Properties p = new Properties();
		for (Feature f : Modules.ALL) {
			if (f.category != Feature.Category.CONFIG) {
				p.setProperty(f.name, String.valueOf(f.isEnabled()));
			}
		}
		try (OutputStream out = Files.newOutputStream(file())) {
			p.store(out, "Axeor Client");
		} catch (IOException ignored) {
		}
	}

	public static void load() {
		Path path = file();
		if (!Files.exists(path)) {
			return;
		}
		Properties p = new Properties();
		try (InputStream in = Files.newInputStream(path)) {
			p.load(in);
		} catch (IOException e) {
			return;
		}
		for (Feature f : Modules.ALL) {
			if (f.category != Feature.Category.CONFIG) {
				f.setEnabled(Boolean.parseBoolean(p.getProperty(f.name, String.valueOf(f.isEnabled()))));
			}
		}
	}
}
