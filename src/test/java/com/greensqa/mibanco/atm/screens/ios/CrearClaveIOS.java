package com.greensqa.mibanco.atm.screens.ios;

import com.greensqa.mibanco.atm.screens.CrearClaveScreen;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.Rectangle;
import org.openqa.selenium.WebElement;

import java.time.Duration;
import java.util.Comparator;
import java.util.List;

/**
 * "Crea tu clave de 4 números", observada el 10/12/2026 en BrowserStack (iPhone 15, iOS 17, app 1.0.10):
 * dos SecureTextField (clave y confirmacion); en el registro, dos casillas (Switch) con value 0/1 (reglamento de uso y
 * tratamiento de datos) y el boton "Continuar", deshabilitado hasta completar el formulario.
 * <p>
 * Los nombres accesibles no son estables: con el foco en un campo los campos y casillas se llaman "Clave", "Acepto el
 * reglamento..."; sin foco vienen sin nombre (observado en la ejecucion del 10/12/2026). Por eso se ubican por tipo y
 * orden; los Switch "Mostrar clave" (el ojo de cada campo) se descartan por su tamano.
 * <p>
 * Cada casilla ocupa todo el renglon y su texto tiene un enlace (reglamento, politica de datos): se toca el cuadro de la
 * izquierda para no abrir el enlace, y solo si no esta marcada (un segundo toque la desmarca).
 */
public class CrearClaveIOS extends PantallaIOS implements CrearClaveScreen {

    private static final By TITULO = textoQueEmpieza("Crea tu clave");
    private static final By CLAVE = By.xpath("(//XCUIElementTypeSecureTextField)[1]");
    private static final By CONFIRMACION = By.xpath("(//XCUIElementTypeSecureTextField)[2]");
    private static final By CASILLAS = By.className("XCUIElementTypeSwitch");
    /** Las casillas de terminos ocupan el renglon; el Switch "Mostrar clave" mide 28 pt. */
    private static final int ANCHO_MINIMO_CASILLA = 200;
    private static final By CONTINUAR = boton("Continuar");
    /** Distancia desde el borde izquierdo del renglon hasta el centro del cuadro de la casilla. */
    private static final int CENTRO_CUADRO = 16;

    @Override
    public boolean estaVisible(Duration espera) {
        return visibleEn(TITULO, espera);
    }

    @Override
    public void ingresarClave(String clave) {
        escribirConTeclado(esperarVisible(CLAVE), clave);
        cerrarTecladoConDone();
    }

    @Override
    public void confirmarClave(String clave) {
        escribirConTeclado(esperarVisible(CONFIRMACION), clave);
        cerrarTecladoConDone();
    }

    @Override
    public void aceptarReglamentoDeUso() {
        marcar(0);
    }

    @Override
    public void aceptarTratamientoDeDatos() {
        marcar(1);
    }

    @Override
    public void continuar() {
        cerrarTecladoConDone();
        tocar(CONTINUAR);
    }

    /** @param indice 0 = reglamento de uso, 1 = tratamiento de datos (orden en pantalla) */
    private void marcar(int indice) {
        WebElement e = casilla(indice);
        if ("1".equals(e.getAttribute("value"))) {
            return;
        }
        Rectangle r = e.getRect();
        tocar(r.x + CENTRO_CUADRO, r.y + CENTRO_CUADRO);
        esperar(espera()).until(d -> "1".equals(casilla(indice).getAttribute("value")));
    }

    private WebElement casilla(int indice) {
        List<WebElement> casillas = driver().findElements(CASILLAS).stream()
                .filter(c -> c.getRect().width >= ANCHO_MINIMO_CASILLA)
                .sorted(Comparator.comparingInt(c -> c.getRect().y)).toList();
        if (casillas.size() <= indice) {
            throw new NoSuchElementException("No se encontro la casilla " + (indice + 1) + " de terminos; casillas: " + casillas.size());
        }
        return casillas.get(indice);
    }
}
