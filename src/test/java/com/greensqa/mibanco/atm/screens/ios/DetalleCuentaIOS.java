package com.greensqa.mibanco.atm.screens.ios;

import com.greensqa.mibanco.atm.screens.DetalleCuentaScreen;
import org.openqa.selenium.By;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.Rectangle;
import org.w3c.dom.Element;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Detalle de cuenta, observado el 10/12/2026 en BrowserStack (iPhone 15, iOS 17, app 1.0.10):
 * <ul>
 *   <li>Titulo "Cuenta" con el boton "Volver"; luego tipo de cuenta, numero, boton "Compartir cuenta", "Saldo
 *       disponible" y su monto, "Saldo en canje" y su monto, la region "Accesos rápidos" y la seccion "Movimientos".</li>
 *   <li>Cada movimiento es un Button cuyo nombre es "descripcion fecha monto" (mismo texto que en Android), sin textos
 *       hijos; el aviso de la seccion es un StaticText dentro de un Other "alert".</li>
 * </ul>
 * Test IDs solicitados a Desarrollo: cuenta_detalle_*.
 */
public class DetalleCuentaIOS extends PantallaIOS implements DetalleCuentaScreen {

    private static final String TITULO = "Cuenta";
    private static final String SALDO_DISPONIBLE_TEXTO = "Saldo disponible";
    private static final String SALDO_EN_CANJE_TEXTO = "Saldo en canje";
    private static final String MOVIMIENTOS_TEXTO = "Movimientos";
    private static final String ACCESOS_RAPIDOS = "Accesos rápidos, region";
    private static final String PROXIMAMENTE = "¡Próximamente!";
    private static final String VOLVER_TEXTO = "Volver";
    private static final String COMPARTIR_TEXTO = "Compartir cuenta";
    private static final String SIN_MOVIMIENTOS = "No tienes movimientos";
    /** Aviso sobre la lista: "Los movimientos mostrados corresponden a las últimas 20 transacciones ...". */
    private static final String ULTIMAS_20 = "Los movimientos";
    private static final String ULTIMAS_20_CLAVE = "últimas 20 transacciones";
    private static final By SALDO_DISPONIBLE = texto(SALDO_DISPONIBLE_TEXTO);
    private static final By VOLVER = boton(VOLVER_TEXTO);
    private static final By COMPARTIR = boton(COMPARTIR_TEXTO);
    private static final int MAX_DESLIZAMIENTOS = 25;
    /** Debajo de esta fraccion de la pantalla termina el encabezado fijo (barra de estado, "Volver" y titulo). */
    private static final double FIN_ENCABEZADO = 0.16;

    @Override
    public boolean estaVisible(Duration espera) {
        return visibleEn(SALDO_DISPONIBLE, espera);
    }

    @Override
    public boolean estaVisible() {
        return presente(SALDO_DISPONIBLE);
    }

    @Override
    public Encabezado encabezado() {
        esperarVisible(SALDO_DISPONIBLE);
        Element raiz = documento(driver().getPageSource()).getDocumentElement();
        List<String> t = textos(raiz);
        List<String> acciones = porNombre(raiz, ACCESOS_RAPIDOS).map(PantallaIOS::textos).orElse(List.of()).stream()
                .filter(x -> !x.equals(PROXIMAMENTE)).toList();
        return new Encabezado(despues(t, TITULO, 1), despues(t, TITULO, 2), despues(t, SALDO_DISPONIBLE_TEXTO, 1),
                despues(t, SALDO_EN_CANJE_TEXTO, 1), presente(COMPARTIR), acciones);
    }

    @Override
    public Movimientos movimientos() {
        Set<String> textos = new LinkedHashSet<>();
        Set<String> registros = new LinkedHashSet<>();
        String anterior = "";
        esperarPantallaQuieta();
        for (int i = 0; i <= MAX_DESLIZAMIENTOS; i++) {
            String fuente = driver().getPageSource();
            Seccion s = seccion(fuente);
            textos.addAll(s.textos());
            registros.addAll(s.registros());
            Optional<String> aviso = textos.stream().filter(DetalleCuentaIOS::esAviso).findFirst();
            if (aviso.isPresent() && aviso.get().startsWith(SIN_MOVIMIENTOS) || fuente.equals(anterior)) {
                break;
            }
            anterior = fuente;
            deslizar("up", 0.33);
            esperarPantallaQuieta();
        }
        String aviso = textos.stream().filter(DetalleCuentaIOS::esAviso).findFirst().orElse("");
        return new Movimientos(aviso.startsWith(SIN_MOVIMIENTOS), aviso, new ArrayList<>(textos), new ArrayList<>(registros));
    }

    /**
     * Vuelve al inicio del detalle y baja de a poco hasta que el movimiento quede completo en pantalla, debajo del
     * encabezado fijo; entonces lo toca por coordenadas.
     */
    @Override
    public void abrirMovimiento(String texto) {
        String buscado = normalizar(texto);
        deslizarAlInicio(MAX_DESLIZAMIENTOS);
        esperarPantallaQuieta();
        Dimension p = pantalla();
        for (int i = 0; i <= MAX_DESLIZAMIENTOS; i++) {
            Optional<Rectangle> r = descendientes(documento(driver().getPageSource()).getDocumentElement()).stream()
                    .filter(e -> "Button".equals(tipo(e)) && buscado.equals(normalizar(nombre(e))))
                    .findFirst().map(PantallaIOS::rect);
            if (r.isPresent() && r.get().y > p.height * FIN_ENCABEZADO && r.get().y + r.get().height < p.height * 0.95) {
                tocar(r.get().x + r.get().width / 2, r.get().y + r.get().height / 2);
                return;
            }
            deslizar("up", 0.25);
            esperarPantallaQuieta();
        }
        throw new NoSuchElementException("No se pudo dejar en pantalla el movimiento: " + texto);
    }

    @Override
    public void volver() {
        tocar(VOLVER);
    }

    /**
     * Textos de la seccion "Movimientos" (lo que sigue al titulo, en el orden del arbol: aviso y movimientos) y los
     * movimientos (botones con monto). En iOS el arbol incluye la pagina completa, no solo lo que esta en pantalla.
     */
    private Seccion seccion(String fuente) {
        List<String> textos = new ArrayList<>();
        List<String> registros = new ArrayList<>();
        boolean enSeccion = false;
        for (Element e : descendientes(documento(fuente).getDocumentElement())) {
            String n = nombre(e).replaceAll("\\s+", " ");
            String t = tipo(e);
            if (!enSeccion) {
                enSeccion = "StaticText".equals(t) && MOVIMIENTOS_TEXTO.equals(n);
                continue;
            }
            if (n.isEmpty() || n.equals(VOLVER_TEXTO) || n.equals(COMPARTIR_TEXTO)) {
                continue;
            }
            if ("StaticText".equals(t) || "Button".equals(t) || "Link".equals(t)) {
                textos.add(n);
            }
            if ("Button".equals(t) && n.contains("$")) {
                registros.add(n);
            }
        }
        return new Seccion(textos, registros);
    }

    private record Seccion(List<String> textos, List<String> registros) {
    }

    private static boolean esAviso(String texto) {
        return texto.startsWith(SIN_MOVIMIENTOS) || texto.startsWith(ULTIMAS_20) && texto.contains(ULTIMAS_20_CLAVE);
    }

    private static String normalizar(String texto) {
        return texto.trim().replaceAll("\\s+", " ");
    }

    /** Texto que esta n posiciones despues de la primera aparicion de la etiqueta; vacio si no hay. */
    static String despues(List<String> textos, String etiqueta, int n) {
        int i = textos.indexOf(etiqueta);
        return i >= 0 && i + n < textos.size() ? textos.get(i + n) : "";
    }
}
