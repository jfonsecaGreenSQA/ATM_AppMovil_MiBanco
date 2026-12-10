package com.greensqa.mibanco.atm.screens.ios;

import com.greensqa.mibanco.atm.config.Config;
import com.greensqa.mibanco.atm.driver.DriverManager;
import io.appium.java_client.AppiumBy;
import io.appium.java_client.ios.IOSDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.Rectangle;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Pause;
import org.openqa.selenium.interactions.PointerInput;
import org.openqa.selenium.interactions.Sequence;
import org.openqa.selenium.support.ui.FluentWait;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Utilidades comunes de los Page Objects iOS (XCUITest en BrowserStack).
 * <p>
 * La UI es la misma web de Modyo dentro de un WKWebView, pero el IPA de QA no permite el contexto WEBVIEW (no es un
 * build de desarrollo): se automatiza el arbol nativo de accesibilidad. Diferencias con Android observadas el
 * 07/12/2026 (iPhone 15, iOS 17, app 1.0.10):
 * <ul>
 *   <li>Los id del HTML no se exponen; los elementos se ubican por su nombre accesible (texto, aria-label).</li>
 *   <li>Los campos del formulario no tienen nombre: se ubican por su tipo (TextField, SecureTextField).</li>
 *   <li>Los textos de una tarjeta pueden venir con visible="false" aunque se vean: al leer el arbol no se filtra por
 *       visibilidad sino por posicion.</li>
 *   <li>Coordenadas en puntos (no pixeles), las mismas de getWindowSize.</li>
 * </ul>
 */
abstract class PantallaIOS {

    /** Coordenada x del margen izquierdo de la pagina (el contenido de la app empieza en x = 16). */
    private static final int MARGEN_SIN_TEXTO = 6;

    protected IOSDriver driver() {
        return DriverManager.ios();
    }

    protected static By nombre(String accesible) {
        return AppiumBy.accessibilityId(accesible);
    }

    /** Predicado NSPredicate de XCUITest, p. ej. "type == 'XCUIElementTypeStaticText' AND name BEGINSWITH 'Hola,'". */
    protected static By predicado(String predicado) {
        return AppiumBy.iOSNsPredicateString(predicado);
    }

    protected static By texto(String exacto) {
        return predicado("type == 'XCUIElementTypeStaticText' AND name == '" + exacto + "'");
    }

    protected static By textoQueEmpieza(String prefijo) {
        return predicado("type == 'XCUIElementTypeStaticText' AND name BEGINSWITH '" + prefijo + "'");
    }

    protected static By boton(String nombre) {
        return predicado("type == 'XCUIElementTypeButton' AND name == '" + nombre + "'");
    }

    protected Duration espera() {
        return Config.segundos("espera.segundos");
    }

    protected WebElement esperarVisible(By by) {
        return esperarVisible(by, espera());
    }

    /**
     * Espera a que el elemento exista en el arbol y tenga tamano. No se usa isDisplayed: en el WKWebView XCUITest
     * informa visible=false para elementos que si se ven.
     */
    protected WebElement esperarVisible(By by, Duration espera) {
        return new FluentWait<>(driver()).withTimeout(espera).pollingEvery(Duration.ofMillis(700))
                .ignoring(NoSuchElementException.class).ignoring(StaleElementReferenceException.class)
                .until(d -> {
                    WebElement e = d.findElement(by);
                    Rectangle r = e.getRect();
                    return r.width > 0 && r.height > 0 ? e : null;
                });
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
        tocar(esperarVisible(by));
    }

    /**
     * Toque en el centro del elemento. En el WKWebView los enlaces (Link) no son accesibles y su texto si: tocar por
     * coordenadas funciona para los dos.
     */
    protected void tocar(WebElement elemento) {
        Rectangle r = elemento.getRect();
        tocar(r.x + r.width / 2, r.y + r.height / 2);
    }

    protected void tocar(int x, int y) {
        driver().executeScript("mobile: tap", Map.of("x", x, "y", y));
    }

    protected void escribir(WebElement campo, String valor) {
        campo.click();
        campo.clear();
        campo.sendKeys(valor);
    }

    /**
     * Escribe tocando las teclas del teclado del dispositivo, como una persona (claves). sendKeys asigna el texto de una
     * vez: el formulario lo muestra, pero en Android el WebView no recibia los eventos de teclado y la clave no se
     * tomaba; en iOS el backend rechazaba la creacion de la clave (10/12/2026). Se usa el mismo criterio en las dos
     * plataformas.
     */
    protected void escribirConTeclado(WebElement campo, String valor) {
        tocar(campo);
        esperar(espera()).until(d -> driver().isKeyboardShown());
        for (char c : valor.toCharArray()) {
            By tecla = predicado("type == 'XCUIElementTypeKey' AND name == '" + c + "'");
            esperarVisible(tecla, Duration.ofSeconds(5)).click();
        }
    }

    /**
     * Cierra el teclado tocando un texto sin accion de la pantalla (p. ej. su titulo): el WebView quita el foco del
     * campo. No se usa hideKeyboard: en un WebView iOS depende del boton "Listo" de la barra del teclado.
     */
    protected void cerrarTecladoTocando(By textoSinAccion) {
        if (!driver().isKeyboardShown()) {
            return;
        }
        List<WebElement> zona = driver().findElements(textoSinAccion);
        if (!zona.isEmpty()) {
            tocar(zona.get(0));
        }
    }

    protected Dimension pantalla() {
        return driver().manage().window().getSize();
    }

    /**
     * Arrastra el contenido una fraccion de la pantalla. "up" avanza hacia abajo en la pagina y "down" vuelve hacia
     * arriba (mismo sentido que en los Page Objects Android). Arrastre lento: sin inercia no se saltan tarjetas.
     * Se arrastra por el margen izquierdo, donde no hay contenido que tocar (ver {@link #arrastrar}).
     */
    protected void deslizar(String direccion, double fraccion) {
        Dimension p = pantalla();
        int alto = (int) (p.height * Math.min(fraccion, 0.6));
        int desde = "up".equals(direccion) ? (int) (p.height * 0.70) : (int) (p.height * 0.30);
        int hasta = "up".equals(direccion) ? desde - alto : desde + alto;
        arrastrar(MARGEN_SIN_TEXTO, desde, MARGEN_SIN_TEXTO, hasta, Duration.ofMillis(600));
    }

    /** Arrastre horizontal dentro de un rectangulo (carruseles): "left" pasa a la siguiente diapositiva. */
    protected void deslizarHorizontal(Rectangle zona, String direccion) {
        int y = zona.y + zona.height / 2;
        int izquierda = zona.x + zona.width / 8;
        int derecha = zona.x + zona.width * 7 / 8;
        boolean siguiente = "left".equals(direccion);
        arrastrar(siguiente ? derecha : izquierda, y, siguiente ? izquierda : derecha, y, Duration.ofMillis(400));
    }

    /**
     * Arrastre W3C: apoya el dedo, lo mueve sin esperar y se detiene antes de levantarlo (sin inercia). No se usa
     * "mobile: dragFromToForDuration": mantiene el dedo al menos medio segundo antes de mover y en el WKWebView eso es
     * una pulsacion larga que selecciona el texto de la pagina; con la seleccion activa el siguiente toque no abre nada
     * (observado el 10/12/2026 al volver al inicio del Home).
     */
    protected void arrastrar(int desdeX, int desdeY, int hastaX, int hastaY, Duration movimiento) {
        PointerInput dedo = new PointerInput(PointerInput.Kind.TOUCH, "dedo");
        Sequence gesto = new Sequence(dedo, 0)
                .addAction(dedo.createPointerMove(Duration.ZERO, PointerInput.Origin.viewport(), desdeX, desdeY))
                .addAction(dedo.createPointerDown(PointerInput.MouseButton.LEFT.asArg()))
                .addAction(new Pause(dedo, Duration.ofMillis(50)))
                .addAction(dedo.createPointerMove(movimiento, PointerInput.Origin.viewport(), hastaX, hastaY))
                .addAction(new Pause(dedo, Duration.ofMillis(250)))
                .addAction(dedo.createPointerUp(PointerInput.MouseButton.LEFT.asArg()));
        driver().perform(List.of(gesto));
    }

    /** Espera a que el arbol de UI deje de cambiar (inercia tras un deslizamiento, animaciones). */
    protected void esperarPantallaQuieta() {
        String[] anterior = {""};
        try {
            new FluentWait<>(driver()).withTimeout(Duration.ofSeconds(6)).pollingEvery(Duration.ofMillis(600)).until(d -> {
                String fuente = d.getPageSource();
                boolean quieta = fuente.equals(anterior[0]);
                anterior[0] = fuente;
                return quieta;
            });
        } catch (TimeoutException e) {
            // La pantalla sigue cambiando (p. ej. una animacion): se continua con lo que muestra
        }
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
            deslizar("down", 0.6);
        }
    }

    protected WebDriverWait esperar(Duration espera) {
        return new WebDriverWait(driver(), espera);
    }

    // --- formularios (Keycloak: login, registro, recuperacion) ---

    /** Distancia vertical entre el centro del select de tipo de documento y el del campo de numero (56 pt + 16 pt). */
    private static final int SELECT_SOBRE_NUMERO = 72;

    /**
     * El select "Tipo de documento" es un Other sin nombre que esta 72 puntos por encima del campo de numero; al tocarlo
     * iOS muestra una lista con un boton por opcion.
     */
    protected void seleccionarTipoDocumento(By campoNumero, String opcion) {
        Rectangle numero = esperarVisible(campoNumero).getRect();
        tocar(numero.x + numero.width / 2, numero.y + numero.height / 2 - SELECT_SOBRE_NUMERO);
        tocar(esperarVisible(boton(opcion)));
        esperar(espera()).until(d -> opcion.equals(tipoDocumentoSobre(campoNumero)));
    }

    /** Value del select: el Other accesible que esta justo encima del campo de numero, con su mismo ancho. */
    protected String tipoDocumentoSobre(By campoNumero) {
        Rectangle numero = esperarVisible(campoNumero).getRect();
        Element raiz = documento(driver().getPageSource()).getDocumentElement();
        return descendientes(raiz).stream()
                .filter(e -> "Other".equals(tipo(e)) && "true".equals(e.getAttribute("accessible")))
                .filter(e -> entero(e, "width") == numero.width && entero(e, "x") == numero.x)
                .filter(e -> Math.abs(entero(e, "y") + entero(e, "height") / 2
                        - (numero.y + numero.height / 2 - SELECT_SOBRE_NUMERO)) <= 12)
                .findFirst().map(e -> e.getAttribute("value").trim()).orElse("");
    }

    /**
     * Cierra el teclado con el boton "Done" de su barra. En las hojas y formularios del WebView el teclado tapa los
     * botones de abajo (p. ej. "Validar" del OTP): un toque sobre ellos cae en la barra del teclado.
     */
    protected void cerrarTecladoConDone() {
        List<WebElement> listo = driver().findElements(predicado(
                "type == 'XCUIElementTypeButton' AND (name == 'Done' OR name == 'Listo' OR name == 'OK')"));
        if (!listo.isEmpty()) {
            listo.get(0).click();
            esperar(Duration.ofSeconds(3)).until(d -> !driver().isKeyboardShown());
        }
    }

    // --- avisos de la app ---

    /** Sufijo con que el WKWebView expone un dialogo modal (role="dialog"): "¿Quieres cerrar sesión?, web dialog". */
    private static final String DIALOGO_WEB = ", web dialog";

    /**
     * Aviso modal de la app en pantalla (mb-message-modal en Android): titulo y descripcion. Se reconoce por el dialogo
     * web o, si el WebView no lo expone como dialogo, por el boton "Entiendo" que tienen todos los avisos.
     *
     * @return {titulo, descripcion}; vacio si no hay aviso
     */
    protected Optional<String[]> aviso() {
        Element raiz = documento(driver().getPageSource()).getDocumentElement();
        List<Element> todos = descendientes(raiz);
        int inicio = -1;
        String titulo = "";
        for (int i = 0; i < todos.size(); i++) {
            String n = nombre(todos.get(i));
            if ("Other".equals(tipo(todos.get(i))) && n.endsWith(DIALOGO_WEB)) {
                inicio = i;
                titulo = n.substring(0, n.length() - DIALOGO_WEB.length()).trim();
                break;
            }
        }
        if (inicio < 0) {
            int entiendo = -1;
            for (int i = 0; i < todos.size(); i++) {
                if ("Button".equals(tipo(todos.get(i))) && "Entiendo".equals(nombre(todos.get(i)))) {
                    entiendo = i;
                }
            }
            if (entiendo < 0) {
                return Optional.empty();
            }
            // Sin dialogo expuesto: titulo y descripcion son los dos textos anteriores al boton
            List<String> previos = new ArrayList<>();
            for (int i = entiendo - 1; i >= 0 && previos.size() < 3; i--) {
                Element e = todos.get(i);
                if ("StaticText".equals(tipo(e)) && !nombre(e).isEmpty() && !nombre(e).startsWith("Ref.")) {
                    previos.add(0, nombre(e));
                }
            }
            if (previos.isEmpty()) {
                return Optional.empty();
            }
            String desc = previos.size() > 1 ? previos.get(previos.size() - 1) : "";
            return Optional.of(new String[]{previos.size() > 1 ? previos.get(previos.size() - 2) : previos.get(0), desc});
        }
        String descripcion = "";
        for (int i = inicio + 1; i < todos.size(); i++) {
            Element e = todos.get(i);
            String n = nombre(e);
            if ("StaticText".equals(tipo(e)) && !n.isEmpty() && !n.equals(titulo) && !n.startsWith("Ref.")) {
                descripcion = n;
                break;
            }
        }
        return Optional.of(new String[]{titulo, descripcion});
    }

    /** Texto del aviso como lo arma Android: "Titulo. Descripcion". */
    protected static String textoAviso(String[] aviso) {
        return (aviso[0] + ". " + aviso[1]).trim();
    }

    // --- lectura del arbol de UI ---

    protected static Document documento(String xml) {
        try {
            DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
            f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            return f.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo leer el arbol de UI de iOS", e);
        }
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

    /** Tipo sin prefijo: "StaticText", "Link", "Button", "Other"... */
    protected static String tipo(Element e) {
        return e.getTagName().replace("XCUIElementType", "");
    }

    protected static String nombre(Element e) {
        return e.getAttribute("name").trim();
    }

    protected static int entero(Element e, String atributo) {
        String v = e.getAttribute(atributo);
        return v.isBlank() ? 0 : Integer.parseInt(v);
    }

    protected static Rectangle rect(Element e) {
        return new Rectangle(entero(e, "x"), entero(e, "y"), entero(e, "height"), entero(e, "width"));
    }

    /** Primer elemento cuyo nombre es exactamente ese, en el orden del arbol. */
    protected static Optional<Element> porNombre(Element raiz, String nombre) {
        return descendientes(raiz).stream().filter(d -> nombre.equals(nombre(d))).findFirst();
    }

    /** Nombres de los textos (StaticText) del elemento, en orden, sin vacios ni repetidos consecutivos. */
    protected static List<String> textos(Element e) {
        List<String> r = new ArrayList<>();
        for (Element d : descendientes(e)) {
            String n = nombre(d);
            if ("StaticText".equals(tipo(d)) && !n.isEmpty() && (r.isEmpty() || !r.get(r.size() - 1).equals(n))) {
                r.add(n);
            }
        }
        return r;
    }
}
