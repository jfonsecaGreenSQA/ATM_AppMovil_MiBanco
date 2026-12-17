package com.greensqa.mibanco.atm.screens.android;

import com.greensqa.mibanco.atm.config.Config;
import com.greensqa.mibanco.atm.driver.DriverManager;
import io.appium.java_client.AppiumBy;
import io.qameta.allure.Allure;
import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.nativekey.AndroidKey;
import io.appium.java_client.android.nativekey.KeyEvent;
import org.openqa.selenium.By;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.Rectangle;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.remote.RemoteWebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Utilidades comunes de los Page Objects Android. La UI es web (Modyo) dentro de un WebView:
 * los id del HTML se exponen como resource-id sin prefijo de paquete, por eso se ubican con UiSelector.
 */
abstract class PantallaAndroid {

    private final Map<By, Rectangle> posicionesConocidas = new HashMap<>();

    protected AndroidDriver driver() {
        return DriverManager.android();
    }

    protected static By rid(String resourceId) {
        return AppiumBy.androidUIAutomator("new UiSelector().resourceId(\"" + resourceId + "\")");
    }

    protected static By uiSelector(String selector) {
        return AppiumBy.androidUIAutomator(selector);
    }

    protected Duration espera() {
        return Config.segundos("espera.segundos");
    }

    protected WebElement esperarVisible(By by) {
        return esperarVisible(by, espera());
    }

    protected WebElement esperarVisible(By by, Duration espera) {
        return new WebDriverWait(driver(), espera).until(ExpectedConditions.visibilityOfElementLocated(by));
    }

    protected boolean visibleEn(By by, Duration espera) {
        try {
            esperarVisible(by, espera);
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    /** Verificacion inmediata, sin espera. */
    protected boolean presente(By by) {
        return !driver().findElements(by).isEmpty();
    }

    protected void tocar(By by) {
        tocar(new WebDriverWait(driver(), espera()).until(ExpectedConditions.elementToBeClickable(by)));
    }

    /**
     * Toque por gesto: en el WebView, element.click() de UiAutomator2 tarda ~10 s esperando la sincronizacion
     * de accesibilidad; clickGesture toca el centro del elemento en menos de 1 s (medido en el emulador).
     */
    protected void tocar(WebElement elemento) {
        driver().executeScript("mobile: clickGesture", Map.of("elementId", ((RemoteWebElement) elemento).getId()));
    }

    /**
     * Toca un boton que se vuelve a tocar tras un aviso (reintento por indisponibilidad). Al cerrar el aviso el WebView
     * a veces deja de publicar el formulario en el arbol de UI: solo queda el titulo "Ingresa a Mibanco", aunque el
     * boton se ve en pantalla (observado el 10/12/2026 en el documento del registro, emulador y BrowserStack). El
     * formulario no cambia de lugar, asi que si el boton no aparece se toca la posicion donde se toco la vez anterior.
     * La posicion se recuerda por instancia del Page Object, nunca entre pantallas distintas.
     */
    protected void tocarConPosicionConocida(By by) {
        Rectangle conocida = posicionesConocidas.get(by);
        if (conocida == null) {
            WebElement e = new WebDriverWait(driver(), espera()).until(ExpectedConditions.elementToBeClickable(by));
            posicionesConocidas.put(by, e.getRect());
            tocar(e);
            return;
        }
        try {
            WebElement e = new WebDriverWait(driver(), Config.segundos("espera.elemento.webview.segundos"))
                    .until(ExpectedConditions.elementToBeClickable(by));
            posicionesConocidas.put(by, e.getRect());
            tocar(e);
        } catch (TimeoutException e) {
            Allure.step("El boton no estaba en el arbol de UI tras cerrar el aviso; se toco su posicion anterior");
            driver().executeScript("mobile: clickGesture", Map.of(
                    "x", conocida.x + conocida.width / 2, "y", conocida.y + conocida.height / 2));
        }
    }

    private static final By OPCION_SELECTOR_NATIVO = uiSelector("new UiSelector().resourceId(\"android:id/text1\")");

    /**
     * Elige una opcion de un select HTML, que Android muestra como dialogo nativo. En BrowserStack (Samsung S23,
     * 11/12/2026), en el segundo login de la misma sesion el dialogo se volvio a abrir solo tras elegir la opcion y
     * quedo tapando el boton Ingresar mientras los campos se llenaban por detras. Por eso se confirma que el dialogo
     * se cerro.
     */
    protected void elegirEnSelectorNativo(By campo, String texto) {
        tocar(campo);
        tocar(uiSelector("new UiSelector().resourceId(\"android:id/text1\").text(\"" + texto + "\")"));
        esperarPantallaQuieta();
        cerrarSelectorNativoAbierto();
    }

    private static final By MENU_SELECCION_TEXTO =
            uiSelector("new UiSelector().textMatches(\"(?i)^(copy|copiar|select all|seleccionar todo)$\")");

    /**
     * Deja el formulario listo antes de tocar Continuar. En el emulador (16/12/2026) se vieron dos estorbos: el
     * selector del tipo de documento se volvio a abrir y tapo Continuar (registro con CE), y el toque que cierra el
     * teclado cayo como pulsacion larga sobre el titulo y dejo una palabra seleccionada con el menu Copy/Share, de
     * modo que el toque en Continuar solo quito la seleccion (recuperacion de clave).
     */
    protected void despejarAntesDeContinuar() {
        cerrarSelectorNativoAbierto();
        if (presente(MENU_SELECCION_TEXTO)) {
            Allure.step("Habia texto seleccionado con su menu (Copiar, Compartir) sobre el formulario; se quito tocando una zona vacia");
            quitarSeleccionDeTexto(0.60);
        }
    }

    /** Indica si aparece, dentro de la espera, el menu de texto seleccionado (Copiar, Compartir, Seleccionar todo). */
    protected boolean menuSeleccionTextoVisible(Duration espera) {
        return visibleEn(MENU_SELECCION_TEXTO, espera);
    }

    /** Quita la seleccion de texto tocando una zona sin accion, a la altura indicada como fraccion de la pantalla. */
    protected void quitarSeleccionDeTexto(double fraccionAlto) {
        Dimension d = driver().manage().window().getSize();
        driver().executeScript("mobile: clickGesture", Map.of("x", d.width / 2, "y", (int) (d.height * fraccionAlto)));
        esperarPantallaQuieta();
    }

    /** Si quedo abierto el dialogo nativo de un select, lo cierra con Atras (la opcion elegida se conserva). */
    protected void cerrarSelectorNativoAbierto() {
        if (presente(OPCION_SELECTOR_NATIVO)) {
            Allure.step("El selector del tipo de documento quedo abierto tras elegir la opcion; se cerro con Atras");
            driver().pressKey(new KeyEvent(AndroidKey.BACK));
            esperarPantallaQuieta();
        }
    }

    /**
     * Escribe en el campo. Si el WebView vuelve a pintar el formulario entre la busqueda y la escritura
     * (observado el 16/12 en el login: StaleElementReferenceException), busca el campo de nuevo y reintenta.
     */
    protected void escribir(By by, String valor) {
        for (int intento = 1; ; intento++) {
            try {
                WebElement campo = esperarVisible(by);
                tocar(campo);
                campo.clear();
                campo.sendKeys(valor);
                return;
            } catch (org.openqa.selenium.StaleElementReferenceException e) {
                if (intento >= 3) {
                    throw e;
                }
                Allure.step("El formulario se volvio a pintar mientras se escribia; se busco el campo de nuevo");
                esperarPantallaQuieta();
            }
        }
    }

    /**
     * Escribe pulsando teclas reales: setValue de UiAutomator2 asigna el texto sin eventos de teclado y
     * los componentes web que escuchan esos eventos (p. ej. las 6 casillas del OTP) no lo reciben.
     */
    protected void escribirConTeclas(By by, String valor) {
        tocar(esperarVisible(by));
        for (char c : valor.toCharArray()) {
            if (!Character.isDigit(c)) {
                throw new IllegalArgumentException("escribirConTeclas solo admite digitos");
            }
            driver().pressKey(new KeyEvent(AndroidKey.valueOf("DIGIT_" + c)));
        }
    }

    /**
     * Cierra el teclado tocando el encabezado de la pantalla, zona sin accion entre la flecha de volver y los
     * campos: el WebView quita el foco del campo y oculta el teclado. No se usa hideKeyboard: Appium envia la
     * tecla Atras cuando el teclado no cierra con Escape, y en esta app Atras cierra la hoja del OTP o abre el
     * dialogo "¿Estas seguro que quieres salir?".
     */
    protected void ocultarTeclado() {
        ocultarTeclado(0.17);
    }

    /** @param alto proporcion de la altura de la pantalla donde se toca (zona sin accion de esa pantalla) */
    protected void ocultarTeclado(double alto) {
        Dimension pantalla = driver().manage().window().getSize();
        driver().executeScript("mobile: clickGesture", Map.of("x", pantalla.width / 2, "y", (int) (pantalla.height * alto)));
    }

    /**
     * Si el teclado esta abierto lo cierra tocando un texto sin accion de la pantalla (p. ej. su titulo): el WebView
     * quita el foco del campo. En celulares con teclado alto (Samsung S23) el teclado tapa campos y botones que en
     * el emulador quedan visibles. Si el texto no esta en pantalla, usa la franja del encabezado.
     */
    protected void cerrarTecladoTocando(By textoSinAccion) {
        if (!driver().isKeyboardShown()) {
            return;
        }
        List<WebElement> zona = driver().findElements(textoSinAccion);
        if (zona.isEmpty()) {
            ocultarTeclado();
        } else {
            tocar(zona.get(0));
        }
    }

    /** Desliza hacia arriba hasta que el elemento quede completo dentro de la pantalla (maximo 3 intentos). */
    protected WebElement asegurarEnPantalla(By by) {
        Dimension pantalla = driver().manage().window().getSize();
        WebElement e = esperarVisible(by);
        for (int i = 0; i < 3 && e.getRect().y + e.getRect().height > pantalla.height * 0.9; i++) {
            driver().executeScript("mobile: swipeGesture", Map.of(
                    "left", pantalla.width / 4, "top", pantalla.height / 3,
                    "width", pantalla.width / 2, "height", pantalla.height / 3,
                    "direction", "up", "percent", 0.5));
            e = esperarVisible(by);
        }
        return e;
    }

    /**
     * Toca la casilla de un checkbox web en su esquina superior izquierda: el centro del elemento cae
     * sobre los enlaces del texto. Fragil ante cambios de diseno (ver solicitud de Test IDs).
     */
    protected void tocarCasilla(By by) {
        Rectangle r = asegurarEnPantalla(by).getRect();
        int desplazamiento = r.height / 4;
        driver().executeScript("mobile: clickGesture", Map.of("x", r.x + desplazamiento, "y", r.y + desplazamiento));
    }

    /** Desliza el contenido: "up" avanza hacia abajo en la pagina y "down" vuelve hacia arriba. */
    protected void deslizar(String direccion, double porcentaje) {
        Dimension pantalla = driver().manage().window().getSize();
        driver().executeScript("mobile: swipeGesture", Map.of(
                "left", pantalla.width / 4, "top", pantalla.height / 3,
                "width", pantalla.width / 2, "height", pantalla.height / 3,
                "direction", direccion, "percent", porcentaje));
    }

    /**
     * Espera a que la pantalla deje de moverse: tras un deslizamiento el WebView sigue desplazandose por inercia y un
     * toque con la posicion leida antes cae sobre otro elemento (observado el 19/10/2026 en la lista de movimientos).
     */
    protected void esperarPantallaQuieta() {
        String[] anterior = {""};
        try {
            new org.openqa.selenium.support.ui.FluentWait<>(driver()).withTimeout(Duration.ofSeconds(5))
                    .pollingEvery(Duration.ofMillis(400)).until(d -> {
                        String fuente = d.getPageSource();
                        boolean quieta = fuente.equals(anterior[0]);
                        anterior[0] = fuente;
                        return quieta;
                    });
        } catch (TimeoutException e) {
            // La pantalla sigue cambiando (p. ej. una animacion): se continua con lo que muestra
        }
    }

    /**
     * Avanza la pagina arrastrando despacio una fraccion de la pantalla: sin la inercia de un deslizamiento rapido, que
     * en listas largas salta elementos que el WebView solo expone mientras estan en pantalla (observado el 19/10/2026).
     */
    protected void avanzarDespacio(double fraccion) {
        Dimension pantalla = driver().manage().window().getSize();
        // Deslizamiento lento (no dragGesture: en el Home no desplaza la pagina, observado el 19/10/2026)
        driver().executeScript("mobile: swipeGesture", Map.of(
                "left", pantalla.width / 4, "top", (int) (pantalla.height * 0.30),
                "width", pantalla.width / 2, "height", (int) (pantalla.height * 0.45),
                "direction", "up", "percent", Math.min(1.0, fraccion / 0.45), "speed", 900));
    }

    /** Vuelve al inicio de la pagina deslizando hacia arriba hasta que el arbol de UI no cambie. */
    protected void deslizarAlInicio(int maximo) {
        String anterior = "";
        for (int i = 0; i < maximo; i++) {
            String fuente = driver().getPageSource();
            if (fuente.equals(anterior)) {
                return;
            }
            anterior = fuente;
            deslizar("down", 0.8);
        }
    }

    protected static List<String> textos(List<Element> elementos) {
        return elementos.stream().map(d -> d.getAttribute("text").trim()).filter(t -> !t.isEmpty()).toList();
    }

    protected static List<Element> descendientes(Element e) {
        List<Element> r = new ArrayList<>();
        for (Element hijo : hijos(e)) {
            r.add(hijo);
            r.addAll(descendientes(hijo));
        }
        return r;
    }

    protected static List<Element> hijos(Element e) {
        List<Element> r = new ArrayList<>();
        NodeList nodos = e.getChildNodes();
        for (int i = 0; i < nodos.getLength(); i++) {
            if (nodos.item(i) instanceof Element hijo) {
                r.add(hijo);
            }
        }
        return r;
    }

    protected static Document documento(String xml) {
        try {
            DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
            f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            return f.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo leer el arbol de UI del Home", e);
        }
    }

    /** Textos del elemento con ese resource-id (widget de Modyo) en el orden del arbol de UI; vacio si no esta. */
    protected static List<String> textosDelWidget(String fuente, String resourceId) {
        return buscarPorId(documento(fuente).getDocumentElement(), resourceId).map(w -> textos(descendientes(w))).orElse(List.of());
    }

    protected static java.util.Optional<Element> buscarPorId(Element e, String resourceId) {
        if (resourceId.equals(e.getAttribute("resource-id"))) {
            return java.util.Optional.of(e);
        }
        for (Element hijo : hijos(e)) {
            java.util.Optional<Element> w = buscarPorId(hijo, resourceId);
            if (w.isPresent()) {
                return w;
            }
        }
        return java.util.Optional.empty();
    }

    /** Texto que aparece {@code saltos} posiciones despues de la etiqueta; vacio si no esta. */
    protected static String despues(List<String> textos, String etiqueta, int saltos) {
        int i = textos.indexOf(etiqueta);
        return i < 0 || i + saltos >= textos.size() ? "" : textos.get(i + saltos);
    }
}
