package com.greensqa.mibanco.atm.business;

import com.greensqa.mibanco.atm.config.Config;
import com.greensqa.mibanco.atm.control.Iteracion;
import com.greensqa.mibanco.atm.data.Enmascarador;
import com.greensqa.mibanco.atm.data.PoolClientes;
import com.greensqa.mibanco.atm.evidence.Evidencias;
import com.greensqa.mibanco.atm.screens.BienvenidaScreen;
import com.greensqa.mibanco.atm.screens.HomeScreen;
import com.greensqa.mibanco.atm.screens.LoginScreen;
import com.greensqa.mibanco.atm.screens.MenuMasScreen;
import com.greensqa.mibanco.atm.screens.Pantallas;
import io.qameta.allure.Allure;

/** Tareas de negocio del ingreso a la app con documento y clave. Depende solo de contratos de pantalla. */
public class LoginBusiness {

    /** Aviso de la app cuando la clave no corresponde al documento. */
    public static final String DATOS_INCORRECTOS = "Datos incorrectos";

    private final BienvenidaScreen bienvenida = Pantallas.bienvenida();
    private final LoginScreen login = Pantallas.login();
    private final HomeScreen home = Pantallas.home();
    private final MenuMasScreen menuMas = Pantallas.menuMas();
    private final ReintentoIndisponibilidad reintento = new ReintentoIndisponibilidad();

    /**
     * Ingresa con el cliente de la iteracion y espera la respuesta de la app: el Home o un aviso.
     * Con NumDocumento AUTO toma un cliente REGISTRADO con clave del listado.
     *
     * @return tipo de documento que quedo seleccionado en la app
     */
    public String iniciarSesion(Iteracion it) {
        resolverCliente(it);
        impedirIntentoConClaveRechazada(it);
        bienvenida.iniciarSesion();
        login.esperarVisible();
        login.seleccionarTipoDocumento(it.tipoDocumento());
        String tipoSeleccionado = login.tipoDocumentoSeleccionado();
        login.ingresarNumeroDocumento(it.numDocumento());
        login.ingresarClave(it.clave());
        Evidencias.captura("Datos de ingreso diligenciados");
        // El aviso de indisponibilidad borra la clave: se vuelve a escribir antes de reintentar
        reintento.ejecutar("ingresar", login::ingresar, () -> login.ingresarClave(it.clave()),
                () -> home.estaVisible() || home.hayAviso() || login.hayAviso(), Config.segundos("espera.carga.app.segundos"));
        registrarClaveRechazada(it);
        return tipoSeleccionado;
    }

    /**
     * No se intenta el ingreso con una clave que la app ya rechazo (en esta ejecucion o en una anterior): al tercer
     * intento fallido la app bloquea el acceso, y un plan programado repetiria el intento en cada iteracion y en cada
     * corrida. Se levanta al recuperar la clave (38529) o al informar en el control una clave distinta.
     */
    private void impedirIntentoConClaveRechazada(Iteracion it) {
        if (PoolClientes.get().claveRechazada(it.tipoDocumento(), it.numDocumento(), it.clave())) {
            throw new AssertionError("No se intenta el ingreso con " + Enmascarador.documento(it.numDocumento())
                    + ": la app ya rechazo esa clave (Datos incorrectos) y otro intento acerca el bloqueo del acceso."
                    + " Recupere la clave (caso 38529) o informe una clave distinta en el control");
        }
    }

    /**
     * Si la app rechaza la clave ("Datos incorrectos"), venga del listado o del control, el cliente queda FALLIDO de
     * inmediato con esa clave guardada, para que ninguna otra iteracion ni ejecucion la vuelva a intentar.
     */
    private void registrarClaveRechazada(Iteracion it) {
        if (!login.hayAviso()) {
            return;
        }
        String aviso = login.textoAviso();
        if (!aviso.startsWith(DATOS_INCORRECTOS)) {
            return;
        }
        String origen = it.claveDelListado() ? "Clave del listado " : "Clave del control ";
        PoolClientes.get().actualizar(it.tipoDocumento(), it.numDocumento(), PoolClientes.Estado.FALLIDO, it.clave(),
                it.caso().idAzure(), origen + PoolClientes.MARCA_CLAVE_RECHAZADA + " en " + it.idPrueba()
                        + "; no reintentar (al tercer intento la app bloquea el acceso). Revisar o recuperar la clave");
        Allure.step("La app rechazo la clave para " + Enmascarador.documento(it.numDocumento())
                + ": el cliente queda FALLIDO en el listado y no se vuelve a intentar con esa clave");
    }

    public boolean homeVisible() {
        return home.estaVisible(Config.segundos("espera.segundos"));
    }

    public String saludoHome() {
        return home.saludo();
    }

    public boolean menuInferiorVisible() {
        return home.menuInferiorVisible();
    }

    /**
     * Cierra la sesion desde Mas > Cerrar sesion y espera la bienvenida. Sin cerrarla, el siguiente ingreso del mismo
     * cliente responde "Sesion activa" hasta que venza en el servidor.
     *
     * @return true si la app volvio a la bienvenida
     */
    public boolean cerrarSesion() {
        home.abrirMenuMas();
        menuMas.cerrarSesion();
        return bienvenida.estaVisible(Config.segundos("espera.segundos"));
    }

    /** Aviso de error mostrado tras ingresar, o vacio si no hay. */
    public String avisoTrasIngresar() {
        if (login.hayAviso()) {
            return login.textoAviso();
        }
        return home.hayAviso() ? "Aviso en el Home" : "";
    }

    private void resolverCliente(Iteracion it) {
        // Con AUTO, otro componente pudo elegir ya al cliente (p. ej. por producto del Home): se respeta
        if (it.documentoAutomatico() && it.numDocumento() == null) {
            PoolClientes.ClienteRegistrado cliente = PoolClientes.get().registradoConClave(it.tipoDocumento())
                    .orElseThrow(() -> new IllegalStateException("Dato no apto: no hay clientes " + it.tipoDocumento()
                            + " REGISTRADO con clave en el listado"));
            it.usarClienteRegistrado(cliente.numero(), cliente.clave());
        } else if (it.clave() == null) {
            String clave = PoolClientes.get().claveDe(it.tipoDocumento(), it.numDocumento())
                    .orElseThrow(() -> new IllegalStateException("Dato no apto: el documento "
                            + Enmascarador.documento(it.numDocumento()) + " no esta REGISTRADO con clave en el listado;"
                            + " informe la Clave en el control"));
            it.usarClienteRegistrado(it.numDocumento(), clave);
        }
        Allure.step("Cliente de la iteracion: " + Enmascarador.documento(it.numDocumento()));
    }
}
