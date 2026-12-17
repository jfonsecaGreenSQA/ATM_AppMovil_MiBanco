package com.greensqa.mibanco.atm.screens.android;

import com.greensqa.mibanco.atm.data.TipoDocumento;
import com.greensqa.mibanco.atm.evidence.Evidencias;
import com.greensqa.mibanco.atm.screens.LoginScreen;
import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import org.openqa.selenium.Rectangle;

import java.time.Duration;
import java.util.Map;

/** Formulario de login (Keycloak). Selectores observados en el page source del Samsung S23 (Android 16). */
public class LoginAndroid extends PantallaAndroid implements LoginScreen {

    private static final By FORMULARIO = rid("kc-form-login");
    // Enlace sin id; expone su texto como content-desc (Test ID solicitado: login_olvide_clave_link)
    private static final By OLVIDE_MI_CLAVE = AppiumBy.accessibilityId("¿Olvidaste tu contraseña?");
    private static final By TIPO_DOCUMENTO = rid("documentType");
    private static final By NUMERO_DOCUMENTO = rid("username");
    private static final By CLAVE = rid("password");
    private static final By INGRESAR = rid("kc-login");
    private static final By AVISO_TITULO = rid("mb-message-modal-title");
    private static final By AVISO_DESCRIPCION = rid("mb-message-modal-desc");
    // Franja superior sobre el formulario, sin accion aun con el formulario desplazado por el teclado
    private static final double ZONA_SIN_ACCION = 0.06;

    @Override
    public void esperarVisible() {
        esperarVisible(FORMULARIO);
    }

    @Override
    public boolean estaVisible(Duration espera) {
        return visibleEn(FORMULARIO, espera);
    }

    @Override
    public boolean olvideMiClaveVisible(Duration espera) {
        return visibleEn(OLVIDE_MI_CLAVE, espera);
    }

    @Override
    public void olvideMiClave() {
        tocar(OLVIDE_MI_CLAVE);
    }

    @Override
    public void seleccionarTipoDocumento(TipoDocumento tipo) {
        // El <select> HTML se muestra como dialogo nativo de Android
        elegirEnSelectorNativo(TIPO_DOCUMENTO, tipo.textoEnApp());
    }

    @Override
    public String tipoDocumentoSeleccionado() {
        return esperarVisible(TIPO_DOCUMENTO).getText();
    }

    /** Cierra el teclado al terminar: abierto, tapa el campo de la clave y UiAutomator2 no lo encuentra. */
    @Override
    public void ingresarNumeroDocumento(String numero) {
        escribir(NUMERO_DOCUMENTO, numero);
        ocultarTeclado(ZONA_SIN_ACCION);
    }

    @Override
    public void ingresarClave(String clave) {
        asegurarCampoClaveExpuesto();
        escribir(CLAVE, clave);
        ocultarTeclado(ZONA_SIN_ACCION);
    }

    /**
     * Con la app 0.1.10 (emulador, 07/12/2026) Chromium a veces no publica en el arbol de accesibilidad el input de la
     * clave: su contenedor aparece, pero sin el EditText "password", aunque el campo se ve en pantalla. Tocar el campo
     * le da el foco y el WebView lo publica. Se toca debajo del numero de documento (el contenedor de la clave esta a
     * 1,24 veces la altura del campo de numero, medido en el arbol de UI) y queda registrado en la evidencia.
     */
    private void asegurarCampoClaveExpuesto() {
        if (visibleEn(CLAVE, Duration.ofSeconds(5))) {
            return;
        }
        Rectangle numero = esperarVisible(NUMERO_DOCUMENTO).getRect();
        driver().executeScript("mobile: clickGesture", Map.of(
                "x", numero.x + numero.width / 2, "y", numero.y + numero.height / 2 + (int) (numero.height * 1.24)));
        Evidencias.texto("Campo de clave no expuesto",
                "El input 'password' no estaba en el arbol de accesibilidad; se toco su posicion para darle el foco");
    }

    /**
     * Toca Ingresar. Con el emulador lento (corrida c08 del 17/12/2026) el toque llego como pulsacion larga: el WebView
     * selecciono el texto del boton, mostro el menu Copy/Share y no envio el formulario, asi que no se gasto ningun
     * intento de clave. Si aparece ese menu, se quita la seleccion tocando la franja sin accion y se toca Ingresar una
     * sola vez mas; un formulario enviado nunca muestra ese menu, por lo que el reintento no duplica el intento de clave.
     */
    @Override
    public void ingresar() {
        // El dialogo del tipo de documento puede volver a abrirse despues de elegir la opcion y tapar Ingresar
        cerrarSelectorNativoAbierto();
        if (menuSeleccionTextoVisible(Duration.ofMillis(300))) {
            quitarSeleccionDeTexto(ZONA_SIN_ACCION);
        }
        tocar(INGRESAR);
        if (menuSeleccionTextoVisible(Duration.ofSeconds(2))) {
            Evidencias.texto("Toque en Ingresar convertido en pulsacion larga",
                    "El toque selecciono el texto del boton (menu Copiar, Compartir) y no envio el formulario; "
                            + "se quito la seleccion y se toco Ingresar de nuevo");
            quitarSeleccionDeTexto(ZONA_SIN_ACCION);
            tocar(INGRESAR);
        }
    }

    @Override
    public boolean hayAviso() {
        return presente(AVISO_TITULO);
    }

    @Override
    public String textoAviso() {
        String titulo = esperarVisible(AVISO_TITULO).getText();
        String descripcion = presente(AVISO_DESCRIPCION) ? driver().findElement(AVISO_DESCRIPCION).getText() : "";
        return (titulo + ". " + descripcion).trim();
    }
}
