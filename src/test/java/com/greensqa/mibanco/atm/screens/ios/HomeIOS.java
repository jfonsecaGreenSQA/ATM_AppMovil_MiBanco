package com.greensqa.mibanco.atm.screens.ios;

import com.greensqa.mibanco.atm.screens.HomeScreen;
import com.greensqa.mibanco.atm.screens.ObservacionCarga;
import com.greensqa.mibanco.atm.screens.ProductoHome;
import org.openqa.selenium.By;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.Rectangle;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebElement;
import org.w3c.dom.Element;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Home del cliente. Estructura del arbol nativo observada el 07/12/2026 en BrowserStack (iPhone 15, iOS 17, app 1.0.10):
 * <ul>
 *   <li>Cada seccion es un Other "Tus cuentas, region", "Tus créditos, region", "Exclusivo para ti, region".</li>
 *   <li>Cada diapositiva de un carrusel es un Other "1 of 2" (cuentas o campanas).</li>
 *   <li>Cuenta: Link con el titulo ("Cuentas de ahorro **** 0450"), boton "Ocultar montos" y el saldo como texto
 *       (con visible="false" aunque se vea).</li>
 *   <li>Credito: Link cuyo nombre resume la tarjeta ("Préstamos $24.153.996,19 Cuota vence 20 Ago").</li>
 *   <li>Campana: Link "Promo 2 (se abre en una nueva pestaña)".</li>
 *   <li>Menu inferior: Other "Main Menu, navigation" con los botones Inicio, Operaciones, QR, Para ti, Más.</li>
 * </ul>
 */
public class HomeIOS extends PantallaIOS implements HomeScreen {

    private static final By SALUDO = textoQueEmpieza("Hola,");
    private static final By PREGUNTA = textoQueEmpieza("¿Qué quieres");
    private static final By ULTIMO_INGRESO = textoQueEmpieza("Último ingreso");
    /** Menu inferior: esta en todas las pantallas de la sesion autenticada. */
    private static final By MENU = predicado("type == 'XCUIElementTypeOther' AND name == 'Main Menu, navigation'");
    private static final By MENU_INICIO = boton("Inicio");
    private static final By MENU_MAS = boton("Más");
    private static final By AVISO = boton("Entiendo");
    /** Algun monto ya cargado (sin skeleton). Se busca en el arbol completo: los montos vienen con visible="false". */
    private static final By MONTO = predicado("type == 'XCUIElementTypeStaticText' AND name BEGINSWITH '$'");
    private static final String REGION_CUENTAS = "Tus cuentas, region";
    private static final String REGION_CREDITOS = "Tus créditos, region";
    private static final String REGION_CAMPANAS = "Exclusivo para ti, region";
    private static final String MENU_NAVEGACION = "Main Menu, navigation";
    private static final String TITULO_CAMPANAS = "Exclusivo para ti";
    private static final Pattern DIAPOSITIVA = Pattern.compile("^(\\d+) of (\\d+)$");
    /** Nombre de una tarjeta: "Préstamos $71.454.146,91 Cuota vencio 1 Jun" = antes del monto, monto, estado. */
    private static final Pattern TARJETA_DESC = Pattern.compile("^(.*?)\\s*(\\$[\\d.]+(?:,\\d+)?)\\s*(.*)$");
    private static final String NUEVA_PESTANA = "(se abre en una nueva pestaña)";
    private static final String BANNER_PRE_APROBADO = "Tienes un crédito pre-aprobado";
    private static final String OCULTAR_MONTOS = "Ocultar montos";
    private static final List<String> TITULOS_CREDITO = List.of("Cupo rotativo", "Crédito rotativo", "Préstamos");
    private static final int MAX_DESLIZAMIENTOS = 5;
    private static final int MAX_PASOS_PRODUCTOS = 20;

    @Override
    public boolean estaVisible(Duration espera) {
        return visibleEn(SALUDO, espera) && visibleEn(MENU, Duration.ofSeconds(5));
    }

    @Override
    public boolean estaVisible() {
        return presente(SALUDO) || presente(MENU);
    }

    @Override
    public String saludo() {
        return esperarVisible(SALUDO).getAttribute("name").trim();
    }

    @Override
    public String preguntaActividad() {
        return esperarVisible(PREGUNTA).getAttribute("name").trim();
    }

    @Override
    public Optional<String> ultimoIngreso() {
        // Se muestra junto con el saludo: si no esta en unos segundos, el cliente no tenia ingresos previos
        if (!visibleEn(ULTIMO_INGRESO, Duration.ofSeconds(5))) {
            return Optional.empty();
        }
        List<WebElement> e = driver().findElements(ULTIMO_INGRESO);
        if (e.isEmpty()) {
            return Optional.empty();
        }
        String etiqueta = e.get(0).getAttribute("name").trim();
        if (!etiqueta.endsWith(":")) {
            return Optional.of(etiqueta);
        }
        // En iOS la etiqueta y la fecha son dos textos en la misma linea: "Último ingreso:" y "07/12/2026 - 18:13:52"
        Rectangle r = e.get(0).getRect();
        Element raiz = documento(driver().getPageSource()).getDocumentElement();
        String fecha = descendientes(raiz).stream()
                .filter(d -> "StaticText".equals(tipo(d)) && Math.abs(entero(d, "y") - r.y) <= 3 && entero(d, "x") > r.x)
                .min(Comparator.comparingInt(d -> entero(d, "x"))).map(PantallaIOS::nombre).orElse("");
        return Optional.of((etiqueta + " " + fecha).trim());
    }

    @Override
    public boolean menuInferiorVisible() {
        return visibleEn(MENU_INICIO, Duration.ofSeconds(5));
    }

    /** "Bre-B" es una imagen y "Pedir Crédito (se abre en una nueva pestaña)" un enlace: se ubican por el inicio del nombre. */
    @Override
    public boolean accesoSuperiorVisible(String nombre) {
        By acceso = predicado("name BEGINSWITH '" + nombre + "' AND type != 'XCUIElementTypeStaticText'");
        if (!visibleEn(acceso, Duration.ofSeconds(10))) {
            return false;
        }
        return driver().findElement(acceso).getRect().y < pantalla().height / 2;
    }

    /** Botones del menu "Main Menu, navigation" ordenados por su posicion horizontal. */
    @Override
    public List<String> accesosMenuInferior() {
        esperarVisible(MENU_INICIO);
        Element raiz = documento(driver().getPageSource()).getDocumentElement();
        Optional<Element> menu = porNombre(raiz, MENU_NAVEGACION);
        List<Element> botones = menu.map(PantallaIOS::descendientes).orElseGet(() -> descendientes(raiz)).stream()
                .filter(e -> "Button".equals(tipo(e)) && !nombre(e).isEmpty())
                .filter(e -> menu.isPresent() || entero(e, "y") >= pantalla().height * 0.85)
                .sorted(Comparator.comparingInt(e -> entero(e, "x")))
                .toList();
        return botones.stream().map(PantallaIOS::nombre).toList();
    }

    /**
     * Lee los productos del arbol de UI: primero recorre el carrusel de cuentas y luego avanza la pagina hasta que el
     * arbol no cambie. El 07/12/2026 el WKWebView exponia todas las diapositivas del carrusel, pero el 11/12/2026
     * (cliente 96**04, "1 of 3") solo expuso la que estaba en pantalla y no se vio su cuenta corriente, que Android si
     * mostro. Por eso se desliza el carrusel y al final se vuelve a la primera diapositiva.
     */
    @Override
    public List<ProductoHome> productos() {
        esperarProductosCargados();
        Set<ProductoHome> productos = new LinkedHashSet<>();
        esperarPantallaQuieta();
        productos.addAll(cuentasDelCarrusel());
        String anterior = "";
        for (int i = 0; i <= MAX_PASOS_PRODUCTOS; i++) {
            String fuente = driver().getPageSource();
            if (fuente.equals(anterior)) {
                break;
            }
            productos.addAll(leerProductos(fuente));
            anterior = fuente;
            deslizar("up", 0.33);
            esperarPantallaQuieta();
        }
        return sinParciales(productos);
    }

    /** Productos de cada diapositiva de "Tus cuentas"; deja el carrusel en la primera diapositiva. */
    private List<ProductoHome> cuentasDelCarrusel() {
        int ancho = pantalla().width;
        String fuente = driver().getPageSource();
        List<ProductoHome> cuentas = new ArrayList<>(leerProductos(fuente));
        int total = diapositivaVisible(fuente, REGION_CUENTAS, ancho).map(e -> {
            Matcher m = DIAPOSITIVA.matcher(nombre(e));
            return m.matches() ? Integer.parseInt(m.group(2)) : 1;
        }).orElse(1);
        int avances = 0;
        for (int i = 1; i < total; i++) {
            Optional<Element> visible = diapositivaVisible(fuente, REGION_CUENTAS, ancho);
            if (visible.isEmpty()) {
                break;
            }
            deslizarHorizontal(rect(visible.get()), "left");
            esperarPantallaQuieta();
            fuente = driver().getPageSource();
            cuentas.addAll(leerProductos(fuente));
            avances++;
        }
        for (int i = 0; i < avances; i++) {
            Optional<Element> visible = diapositivaVisible(fuente, REGION_CUENTAS, ancho);
            if (visible.isEmpty()) {
                break;
            }
            deslizarHorizontal(rect(visible.get()), "right");
            esperarPantallaQuieta();
            fuente = driver().getPageSource();
        }
        return cuentas;
    }

    /** Lecturas de la misma tarjeta (seccion, titulo y monto) se combinan; una sin monto se descarta si hay otra con monto. */
    private static List<ProductoHome> sinParciales(Set<ProductoHome> productos) {
        Map<String, ProductoHome> unicos = new LinkedHashMap<>();
        for (ProductoHome p : productos) {
            boolean hayConMonto = productos.stream().anyMatch(q -> q.seccion() == p.seccion()
                    && q.titulo().equals(p.titulo()) && !q.monto().isEmpty());
            if (p.monto().isEmpty() && hayConMonto) {
                continue;
            }
            unicos.merge(p.seccion() + "|" + p.titulo() + "|" + p.monto(), p, HomeIOS::combinar);
        }
        return new ArrayList<>(unicos.values());
    }

    private static ProductoHome combinar(ProductoHome a, ProductoHome b) {
        return new ProductoHome(a.seccion(), a.titulo(), masLargo(a.etiqueta(), b.etiqueta()), a.monto(),
                masLargo(a.estado(), b.estado()), a.navegable() || b.navegable(), a.ocultarMontos() || b.ocultarMontos());
    }

    private static String masLargo(String a, String b) {
        return b.length() > a.length() ? b : a;
    }

    /**
     * El skeleton (38698) se observa en Android leyendo el WebView por DevTools. En iOS hace falta el contexto WEBVIEW,
     * que el IPA de QA no permite (se solicito a Desarrollo un IPA Debug exportado como Development).
     */
    @Override
    public ObservacionCarga observarCarga() {
        throw new UnsupportedOperationException("La observacion del skeleton (38698) en iOS requiere el contexto WEBVIEW:"
                + " pendiente del IPA Debug/Development solicitado a Desarrollo");
    }

    private void esperarProductosCargados() {
        esperarVisible(SALUDO);
        try {
            esperar(espera()).until(d -> !d.findElements(MONTO).isEmpty());
        } catch (TimeoutException e) {
            // Cliente sin productos con monto: se lee lo que haya
        }
    }

    @Override
    public Campanas campanas() {
        esperarProductosCargados();
        Dimension p = pantalla();
        for (int i = 0; i <= MAX_DESLIZAMIENTOS; i++) {
            List<WebElement> titulo = driver().findElements(texto(TITULO_CAMPANAS));
            if (!titulo.isEmpty() && titulo.get(0).getRect().y < p.height / 2) {
                break;
            }
            deslizar("up", 0.5);
        }
        esperarPantallaQuieta();
        return leerCampanas(driver().getPageSource(), p.width);
    }

    @Override
    public Campanas siguienteCampana() {
        int ancho = pantalla().width;
        String fuente = driver().getPageSource();
        Campanas antes = leerCampanas(fuente, ancho);
        Optional<Element> visible = diapositivaVisible(fuente, REGION_CAMPANAS, ancho);
        if (visible.isEmpty()) {
            return antes;
        }
        deslizarHorizontal(zonaDescubierta(rect(visible.get())), "left");
        try {
            esperar(Duration.ofSeconds(5)).until(d -> leerCampanas(d.getPageSource(), ancho).actual() != antes.actual());
        } catch (TimeoutException e) {
            // Sin otra campana el carrusel no cambia: se devuelve lo que muestra
        }
        return leerCampanas(driver().getPageSource(), ancho);
    }

    /**
     * Parte del carrusel que no tapa el menu inferior. "Exclusivo para ti" es la ultima seccion: con la pagina al final,
     * el menu (fijo) tapa casi todo el banner (observado el 07/12/2026: banner y=759-882, menu desde y=782) y un
     * deslizamiento en el centro del banner cae sobre el menu.
     */
    private Rectangle zonaDescubierta(Rectangle carrusel) {
        List<WebElement> menu = driver().findElements(MENU);
        int limite = menu.isEmpty() ? pantalla().height : menu.get(0).getRect().y;
        int abajo = Math.min(carrusel.y + carrusel.height, limite - 2);
        int alto = Math.max(abajo - carrusel.y, 4);
        return new Rectangle(carrusel.x, carrusel.y, alto, carrusel.width);
    }

    private static Campanas leerCampanas(String fuente, int anchoPantalla) {
        Element raiz = documento(fuente).getDocumentElement();
        Optional<Element> region = porNombre(raiz, REGION_CAMPANAS);
        if (region.isEmpty()) {
            return new Campanas("", "", 1, 1);
        }
        String titulo = descendientes(region.get()).stream().filter(e -> TITULO_CAMPANAS.equals(nombre(e)))
                .findFirst().map(PantallaIOS::nombre).orElse("");
        Optional<Element> visible = diapositivaVisible(fuente, REGION_CAMPANAS, anchoPantalla);
        if (visible.isEmpty()) {
            return new Campanas(titulo, "", 1, 1);
        }
        Matcher m = DIAPOSITIVA.matcher(nombre(visible.get()));
        m.matches();
        String campana = descendientes(visible.get()).stream().map(PantallaIOS::nombre).map(HomeIOS::nombreCampana)
                .filter(n -> !n.isEmpty()).findFirst().orElse("");
        return new Campanas(titulo, campana, Integer.parseInt(m.group(2)), Integer.parseInt(m.group(1)));
    }

    /** "Promo 2 (se abre en una nueva pestaña)" -> "Promo 2"; vacio si no es un banner. */
    private static String nombreCampana(String nombre) {
        return nombre.endsWith(NUEVA_PESTANA) ? nombre.substring(0, nombre.length() - NUEVA_PESTANA.length()).trim() : "";
    }

    /** Diapositiva del carrusel de esa region que esta en pantalla (su x empieza dentro de la mitad izquierda). */
    private static Optional<Element> diapositivaVisible(String fuente, String region, int anchoPantalla) {
        return porNombre(documento(fuente).getDocumentElement(), region).flatMap(r -> descendientes(r).stream()
                .filter(e -> "Other".equals(tipo(e)) && DIAPOSITIVA.matcher(nombre(e)).matches())
                .filter(e -> entero(e, "x") >= 0 && entero(e, "x") < anchoPantalla / 2)
                .findFirst());
    }

    @Override
    public void abrirCuenta(String titulo) {
        if (!mostrarCuenta(titulo)) {
            throw new NoSuchElementException("No se encontro la cuenta '" + titulo + "' en el carrusel; en pantalla: '"
                    + cuentaVisible(driver().getPageSource()) + "'");
        }
        tocar(texto(titulo));
    }

    @Override
    public boolean mostrarProducto(ProductoHome producto) {
        if (producto.seccion() == ProductoHome.Seccion.CUENTAS) {
            return mostrarCuenta(producto.titulo());
        }
        deslizarAlInicio(MAX_DESLIZAMIENTOS + 1);
        esperarPantallaQuieta();
        int alto = pantalla().height;
        String anterior = "";
        for (int i = 0; i <= MAX_PASOS_PRODUCTOS; i++) {
            String fuente = driver().getPageSource();
            Optional<Rectangle> tarjeta = descendientes(documento(fuente).getDocumentElement()).stream()
                    .filter(e -> "Link".equals(tipo(e)))
                    .filter(e -> {
                        String n = nombre(e).replaceAll("\\s+", " ");
                        return n.contains(producto.titulo()) && n.contains(producto.monto());
                    })
                    .findFirst().map(PantallaIOS::rect);
            if (tarjeta.isPresent() && tarjeta.get().y > alto * 0.12 && tarjeta.get().y + tarjeta.get().height < alto * 0.88) {
                return true;
            }
            if (fuente.equals(anterior)) {
                return false;
            }
            anterior = fuente;
            deslizar("up", 0.33);
            esperarPantallaQuieta();
        }
        return false;
    }

    /** Vuelve al inicio del Home y deja en el carrusel "Tus cuentas" la diapositiva de la cuenta con ese titulo. */
    private boolean mostrarCuenta(String titulo) {
        deslizarAlInicio(MAX_DESLIZAMIENTOS + 1);
        esperarPantallaQuieta();
        // Al volver de un detalle el Home se recarga: el carrusel aparece cuando terminan los productos
        esperarProductosCargados();
        int ancho = pantalla().width;
        String fuente = driver().getPageSource();
        int total = diapositivaVisible(fuente, REGION_CUENTAS, ancho).map(e -> {
            Matcher m = DIAPOSITIVA.matcher(nombre(e));
            return m.matches() ? Integer.parseInt(m.group(2)) : 1;
        }).orElse(1);
        for (int i = 1; i < total && !titulo.equals(cuentaVisible(fuente)); i++) {
            Optional<Element> visible = diapositivaVisible(fuente, REGION_CUENTAS, ancho);
            if (visible.isEmpty()) {
                break;
            }
            deslizarHorizontal(rect(visible.get()), "left");
            esperarPantallaQuieta();
            fuente = driver().getPageSource();
        }
        return titulo.equals(cuentaVisible(fuente));
    }

    /** Titulo de la cuenta de la diapositiva en pantalla en "Tus cuentas"; vacio si no hay. */
    private String cuentaVisible(String fuente) {
        return diapositivaVisible(fuente, REGION_CUENTAS, pantalla().width)
                .flatMap(d -> descendientes(d).stream().map(PantallaIOS::nombre).filter(n -> n.startsWith("Cuenta")).findFirst())
                .orElse("");
    }

    private static List<ProductoHome> leerProductos(String fuente) {
        Element raiz = documento(fuente).getDocumentElement();
        List<ProductoHome> productos = new ArrayList<>();
        porNombre(raiz, REGION_CUENTAS).ifPresent(r -> descendientes(r).stream()
                .filter(e -> "Other".equals(tipo(e)) && DIAPOSITIVA.matcher(nombre(e)).matches())
                .forEach(d -> cuenta(d).ifPresent(productos::add)));
        for (Element e : descendientes(raiz)) {
            if (!"Link".equals(tipo(e))) {
                continue;
            }
            String n = nombre(e);
            if (n.startsWith(BANNER_PRE_APROBADO)) {
                tarjeta(ProductoHome.Seccion.BANNER, e).ifPresent(productos::add);
            } else if (n.contains("$") && !n.startsWith("Cuenta")) {
                tarjeta(ProductoHome.Seccion.CREDITOS, e).ifPresent(productos::add);
            }
        }
        return productos;
    }

    /** Diapositiva de "Tus cuentas": titulo, luego etiqueta (tag de la cuenta, si la hay) y monto. */
    private static Optional<ProductoHome> cuenta(Element diapositiva) {
        List<Element> todos = descendientes(diapositiva);
        Optional<Element> titulo = todos.stream().filter(d -> nombre(d).startsWith("Cuenta")).findFirst();
        if (titulo.isEmpty()) {
            return Optional.empty();
        }
        String textoTitulo = nombre(titulo.get());
        List<String> textos = textos(diapositiva).stream().filter(t -> !t.equals(textoTitulo)).toList();
        String monto = textos.stream().filter(t -> t.startsWith("$")).findFirst().orElse("");
        String etiqueta = textos.stream().filter(t -> !t.startsWith("$")).findFirst().orElse("");
        boolean ojo = todos.stream().anyMatch(d -> OCULTAR_MONTOS.equals(nombre(d)));
        boolean navegable = todos.stream().anyMatch(d -> "Link".equals(tipo(d)) && textoTitulo.equals(nombre(d)));
        return Optional.of(new ProductoHome(ProductoHome.Seccion.CUENTAS, textoTitulo, etiqueta, monto, "", navegable, ojo));
    }

    /**
     * Tarjeta de credito o banner: el nombre del enlace resume la tarjeta (titulo, [etiqueta], monto, [estado]); el
     * titulo es su primer texto.
     */
    private static Optional<ProductoHome> tarjeta(ProductoHome.Seccion seccion, Element tarjeta) {
        List<String> textos = textos(tarjeta);
        String resumen = nombre(tarjeta).replaceAll("\\s+", " ").trim();
        Matcher desc = TARJETA_DESC.matcher(resumen);
        if (desc.matches()) {
            String antesDelMonto = desc.group(1).trim();
            String titulo = !textos.isEmpty() && antesDelMonto.startsWith(textos.get(0)) && !textos.get(0).startsWith("$")
                    ? textos.get(0) : tituloConocido(antesDelMonto);
            return Optional.of(new ProductoHome(seccion, titulo, antesDelMonto.substring(titulo.length()).trim(),
                    desc.group(2), desc.group(3).trim(), true, false));
        }
        if (textos.isEmpty()) {
            return resumen.isEmpty() ? Optional.empty()
                    : Optional.of(new ProductoHome(seccion, resumen, "", "", "", true, false));
        }
        return Optional.of(new ProductoHome(seccion, textos.get(0), "", "", String.join(" ", textos.subList(1, textos.size())),
                true, false));
    }

    /**
     * Si la tarjeta no expone sus textos por separado, separa el titulo de la etiqueta por los titulos conocidos:
     * el 11/12/2026 el rotativo llego solo como "Cupo rotativo Cupo aprobado $4.000.000,00".
     */
    private static String tituloConocido(String antesDelMonto) {
        return TITULOS_CREDITO.stream().filter(antesDelMonto::startsWith).findFirst().orElse(antesDelMonto);
    }

    @Override
    public void abrirMenuMas() {
        tocar(MENU_MAS);
    }

    @Override
    public boolean hayAviso() {
        return presente(AVISO);
    }
}
