package com.greensqa.mibanco.atm.driver;

import com.greensqa.mibanco.atm.config.Config;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.InteractsWithApps;
import io.appium.java_client.Setting;
import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.options.UiAutomator2Options;
import io.appium.java_client.appmanagement.ApplicationState;
import io.appium.java_client.ios.IOSDriver;
import io.appium.java_client.ios.options.XCUITestOptions;
import org.openqa.selenium.SessionNotCreatedException;

import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.time.Duration;
import java.util.function.Supplier;

/**
 * Unico punto que crea el driver, segun las propiedades "plataforma" y "android.ejecucion":
 * <ul>
 *   <li>android + local: Appium en este equipo con UiAutomator2 (emulador o celular por USB). La sesion no reinstala ni
 *       lanza la app (noReset + autoLaunch=false): cada flujo decide con {@link #asegurarAppEnPrimerPlano()} si
 *       continua o abre la app.</li>
 *   <li>android + browserstack: UiAutomator2 en un celular real de BrowserStack App Automate. Cada iteracion es una
 *       sesion nueva con la app recien instalada; sin adb (no hay logcat, SMS ni DevTools del WebView).</li>
 *   <li>ios: XCUITest en BrowserStack App Automate ({@link BrowserStack}). Cada iteracion es una sesion nueva en un
 *       iPhone real con la app recien instalada y abierta.</li>
 * </ul>
 */
public final class DriverManager {

    private static AppiumDriver driver;

    private DriverManager() {
    }

    public static boolean esIOS() {
        return "ios".equalsIgnoreCase(Config.get("plataforma"));
    }

    /** Android en un celular de BrowserStack (no en este equipo). */
    public static boolean esAndroidBrowserStack() {
        return !esIOS() && "browserstack".equalsIgnoreCase(Config.get("android.ejecucion"));
    }

    /**
     * La sesion corre en BrowserStack (iOS o Android remoto): no hay adb, BrowserStack graba el video y guarda los logs,
     * y cada iteracion empieza con la app recien instalada.
     */
    public static boolean enBrowserStack() {
        return esIOS() || esAndroidBrowserStack();
    }

    /**
     * @param nombreSesion nombre de la sesion en BrowserStack (IdPrueba y caso); en Android local no se usa
     */
    public static AppiumDriver iniciar(String nombreSesion) {
        if (esIOS()) {
            driver = crear(() -> new IOSDriver(BrowserStack.hub(), opcionesIOS(nombreSesion)));
        } else if (esAndroidBrowserStack()) {
            driver = crear(() -> new AndroidDriver(BrowserStack.hub(), opcionesAndroidBrowserStack(nombreSesion)));
        } else {
            driver = crear(() -> new AndroidDriver(url(Config.get("appium.url")), opcionesAndroid()));
        }
        if (driver instanceof AndroidDriver android) {
            // El WebView casi nunca queda "idle": sin este ajuste UiAutomator2 espera hasta 10 s antes de cada comando
            android.setSetting(Setting.WAIT_FOR_IDLE_TIMEOUT, Config.entero("uiautomator.idle.ms"));
        }
        return driver;
    }

    private static UiAutomator2Options opcionesAndroid() {
        UiAutomator2Options opciones = new UiAutomator2Options()
                .setAppPackage(paquete())
                .setAppActivity(Config.get("app.activity"))
                .setNoReset(true)
                .setNewCommandTimeout(Duration.ofMinutes(5))
                .setUiautomator2ServerLaunchTimeout(Duration.ofSeconds(90));
        opciones.setCapability("appium:autoLaunch", false);
        // Con el equipo sin memoria libre adb responde lento: el limite por defecto (20 s) corta los comandos
        opciones.setCapability("appium:adbExecTimeout", Config.entero("adb.timeout.ms"));
        String udid = Config.get("device.udid");
        if (!udid.isBlank()) {
            opciones.setUdid(udid);
        }
        return opciones;
    }

    /**
     * Celular real de BrowserStack: BrowserStack instala el APK subido (custom_id) al crear la sesion. La app no se lanza
     * sola (autoLaunch=false), igual que en local: la abre el flujo de inicio.
     */
    private static UiAutomator2Options opcionesAndroidBrowserStack(String nombreSesion) {
        UiAutomator2Options opciones = new UiAutomator2Options()
                .setApp(BrowserStack.app())
                .setDeviceName(Config.get("browserstack.android.dispositivo"))
                .setPlatformVersion(Config.get("browserstack.android.os.version"))
                .setAppPackage(paquete())
                .setAppActivity(Config.get("app.activity"))
                .setAutoGrantPermissions(true)
                .setNewCommandTimeout(Duration.ofMinutes(5))
                .setUiautomator2ServerLaunchTimeout(Duration.ofSeconds(90));
        opciones.setCapability("appium:autoLaunch", false);
        opciones.setCapability("bstack:options", BrowserStack.opciones(nombreSesion));
        return opciones;
    }

    private static XCUITestOptions opcionesIOS(String nombreSesion) {
        XCUITestOptions opciones = new XCUITestOptions()
                .setApp(BrowserStack.app())
                .setDeviceName(Config.get("browserstack.dispositivo"))
                .setPlatformVersion(Config.get("browserstack.os.version"))
                .setNewCommandTimeout(Duration.ofMinutes(5))
                // Dialogos del sistema (notificaciones, ubicacion) se aceptan solos: no son parte de los casos
                .setAutoAcceptAlerts(true);
        // El arbol del WebView es grande: sin este limite cada consulta de XCUITest puede tardar varios segundos
        opciones.setCapability("appium:snapshotMaxDepth", Config.entero("ios.snapshot.max.depth"));
        opciones.setCapability("bstack:options", BrowserStack.opciones(nombreSesion));
        return opciones;
    }

    private static AppiumDriver crear(Supplier<AppiumDriver> fabrica) {
        int intentos = Config.entero("sesion.intentos");
        for (int intento = 1; ; intento++) {
            try {
                return fabrica.get();
            } catch (SessionNotCreatedException e) {
                // Android: falla transitoria de adb. BrowserStack: dispositivo no disponible en ese momento
                if (intento >= intentos) {
                    throw e;
                }
                System.err.println("[DRIVER] No se pudo crear la sesion (intento " + intento + " de " + intentos + "): "
                        + e.getMessage().lines().findFirst().orElse(""));
            }
        }
    }

    static URL url(String url) {
        try {
            return URI.create(url).toURL();
        } catch (MalformedURLException | IllegalArgumentException e) {
            throw new IllegalStateException("URL de Appium invalida: " + url, e);
        }
    }

    public static AppiumDriver driver() {
        if (driver == null) {
            throw new IllegalStateException("No hay sesion de Appium activa");
        }
        return driver;
    }

    /** Driver de Android para los Page Objects y utilidades que usan comandos propios de UiAutomator2. */
    public static AndroidDriver android() {
        if (driver() instanceof AndroidDriver android) {
            return android;
        }
        throw new IllegalStateException("La sesion activa no es de Android (plataforma=" + Config.get("plataforma") + ")");
    }

    /** Driver de iOS para los Page Objects de XCUITest. */
    public static IOSDriver ios() {
        if (driver() instanceof IOSDriver ios) {
            return ios;
        }
        throw new IllegalStateException("La sesion activa no es de iOS (plataforma=" + Config.get("plataforma") + ")");
    }

    public static boolean activo() {
        return driver != null;
    }

    private static InteractsWithApps apps() {
        return (InteractsWithApps) driver();
    }

    /** @return true si la app ya estaba en primer plano; false si hubo que abrirla. */
    public static boolean asegurarAppEnPrimerPlano() {
        if (apps().queryAppState(paquete()) == ApplicationState.RUNNING_IN_FOREGROUND) {
            return true;
        }
        apps().activateApp(paquete());
        return false;
    }

    /** Cierra y vuelve a abrir la app (cuando esta en primer plano pero no en la pantalla esperada). */
    public static void reiniciarApp() {
        apps().terminateApp(paquete());
        apps().activateApp(paquete());
    }

    public static String udid() {
        Object udid = driver().getCapabilities().getCapability("udid");
        if (udid == null) {
            udid = driver().getCapabilities().getCapability("appium:udid");
        }
        return udid == null ? Config.get("device.udid") : udid.toString();
    }

    public static String capacidad(String nombre) {
        Object v = driver().getCapabilities().getCapability(nombre);
        if (v == null) {
            v = driver().getCapabilities().getCapability("appium:" + nombre);
        }
        return v == null ? "" : v.toString();
    }

    /** Paquete Android o bundle id iOS: en esta app son iguales (co.com.mibanco.app.qa). */
    public static String paquete() {
        return Config.get("app.package");
    }

    public static String idSesion() {
        return driver().getSessionId().toString();
    }

    public static void cerrar() {
        if (driver != null) {
            try {
                driver.quit();
            } finally {
                driver = null;
            }
        }
    }
}
