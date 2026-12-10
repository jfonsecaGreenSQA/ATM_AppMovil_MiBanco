package com.greensqa.mibanco.atm.driver;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.greensqa.mibanco.atm.config.Config;

import java.net.URI;
import java.net.URL;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Conexion con BrowserStack App Automate (iOS). Las credenciales NO van en el repositorio: se leen de las variables de
 * entorno BROWSERSTACK_USERNAME y BROWSERSTACK_ACCESS_KEY del usuario de Windows. La app se referencia por el
 * custom_id con que la sube el menu .bat (opcion de subir IPA): asi cada ejecucion usa el ultimo IPA subido.
 */
public final class BrowserStack {

    private static final String API = "https://api-cloud.browserstack.com/app-automate";

    private BrowserStack() {
    }

    public static URL hub() {
        return DriverManager.url(Config.get("browserstack.hub"));
    }

    public static String app() {
        return Config.get("browserstack.app");
    }

    /** Capacidades "bstack:options" de la sesion. */
    public static Map<String, Object> opciones(String nombreSesion) {
        Map<String, Object> o = new LinkedHashMap<>();
        o.put("userName", variable("BROWSERSTACK_USERNAME"));
        o.put("accessKey", variable("BROWSERSTACK_ACCESS_KEY"));
        o.put("projectName", Config.get("browserstack.proyecto"));
        // La ejecucion (carpeta ejecuciones/AAAAMMDD_HHMMSS) agrupa sus iteraciones en un mismo build del dashboard
        o.put("buildName", Config.get("browserstack.build").isBlank() ? "Ejecucion local" : Config.get("browserstack.build"));
        o.put("sessionName", nombreSesion);
        o.put("debug", true);
        o.put("appiumLogs", true);
        o.put("deviceLogs", true);
        // Documentos y claves no deben quedar en claro en los logs de BrowserStack
        o.put("maskCommands", "setValues, getValues, setCookies, getCookies");
        o.put("idleTimeout", 300);
        String appium = Config.get("browserstack.appium.version");
        if (!appium.isBlank()) {
            o.put("appiumVersion", appium);
        }
        return o;
    }

    /** Marca el resultado de la sesion en el dashboard de BrowserStack (por defecto todas quedan "sin estado"). */
    public static void marcarResultado(boolean exitosa, String motivo) {
        String razon = motivo == null ? "" : motivo.replace("\"", "'");
        if (razon.length() > 250) {
            razon = razon.substring(0, 250);
        }
        JsonObject args = new JsonObject();
        args.addProperty("status", exitosa ? "passed" : "failed");
        args.addProperty("reason", razon);
        JsonObject accion = new JsonObject();
        accion.addProperty("action", "setSessionStatus");
        accion.add("arguments", args);
        DriverManager.driver().executeScript("browserstack_executor: " + accion);
    }

    /**
     * Enlaces de la sesion (dashboard publico y video) para adjuntarlos a la evidencia. BrowserStack graba el video de
     * toda la sesion; el enlace publico no requiere iniciar sesion en BrowserStack.
     */
    public static Optional<JsonObject> detalleSesion(String idSesion) {
        try {
            HttpRequest solicitud = HttpRequest.newBuilder(URI.create(API + "/sessions/" + idSesion + ".json"))
                    .timeout(Duration.ofSeconds(20))
                    .header("Authorization", "Basic " + Base64.getEncoder().encodeToString(
                            (variable("BROWSERSTACK_USERNAME") + ":" + variable("BROWSERSTACK_ACCESS_KEY"))
                                    .getBytes(StandardCharsets.UTF_8)))
                    .GET().build();
            HttpResponse<String> r = HttpClient.newHttpClient().send(solicitud, HttpResponse.BodyHandlers.ofString());
            if (r.statusCode() != 200) {
                return Optional.empty();
            }
            return Optional.of(JsonParser.parseString(r.body()).getAsJsonObject().getAsJsonObject("automation_session"));
        } catch (Exception e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            return Optional.empty();
        }
    }

    private static String variable(String nombre) {
        String valor = System.getenv(nombre);
        if (valor == null || valor.isBlank()) {
            valor = System.getProperty(nombre, "");
        }
        if (valor.isBlank()) {
            throw new IllegalStateException("Falta la variable de entorno " + nombre + " (credenciales de BrowserStack). "
                    + "Configurela en las variables de entorno del usuario de Windows; nunca en el repositorio");
        }
        return valor;
    }
}
