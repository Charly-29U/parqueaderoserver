package com.parqueadero.service;

import com.parqueadero.dao.TarifaDAO;
import com.parqueadero.dao.TarifaVehiculoDAO;
import com.parqueadero.model.Tarifa;
import com.parqueadero.model.TarifaVehiculo;
import com.parqueadero.model.UsuarioVehiculo;

public class TarifaService {
    private static TarifaService instancia;
    private TarifaDAO tarifaDAO;
    private TarifaVehiculoDAO tarifaVehiculoDAO;
    private static final int MINUTOS_GRACIA = 0; // Minutos de gracia (0 = sin gracia)

    private TarifaService() {
        this.tarifaDAO = new TarifaDAO();
        this.tarifaVehiculoDAO = new TarifaVehiculoDAO();
    }

    public static TarifaService getInstancia() {
        if (instancia == null) {
            instancia = new TarifaService();
        }
        return instancia;
    }

    public double calcularCosto(long minutosEstacionado) {
        Tarifa tarifa = tarifaDAO.obtenerActual();
        if (tarifa == null) {
            // Tarifa por defecto si no hay configuración
            return calcularCostoPorDefecto(minutosEstacionado);
        }

        // Aplicar minutos de gracia
        long minutosCobrables = Math.max(0, minutosEstacionado - MINUTOS_GRACIA);

        if (minutosCobrables <= 0) {
            return 0.0;
        }

        // Calcular fracciones
        double fracciones = Math.ceil((double) minutosCobrables / tarifa.getMinutos());
        return fracciones * tarifa.getPrecio();
    }

    private double calcularCostoPorDefecto(long minutosEstacionado) {
        long minutosCobrables = Math.max(0, minutosEstacionado - MINUTOS_GRACIA);
        if (minutosCobrables <= 0) {
            return 0.0;
        }
        double fracciones = Math.ceil((double) minutosCobrables / 30.0);
        return fracciones * 2000.0;
    }

    public Tarifa obtenerTarifaActual() {
        return tarifaDAO.obtenerActual();
    }

    public boolean actualizarTarifa(Tarifa tarifa) {
        return tarifaDAO.actualizar(tarifa);
    }

    public int getMinutosGracia() {
        return MINUTOS_GRACIA;
    }

    public TarifaVehiculo obtenerTarifaVehiculo(UsuarioVehiculo.TipoVehiculo tipoVehiculo) {
        if (tipoVehiculo == null) {
            return null;
        }
        TarifaVehiculo tv = tarifaVehiculoDAO.obtenerPorTipo(tipoVehiculo.name());
        if (tv == null) {
            // valores por defecto
            double factor;
            switch (tipoVehiculo) {
                case Carro:
                    factor = 1.0;
                    break;
                case Moto:
                    factor = 0.7;
                    break;
                case Bicicleta:
                    factor = 0.5;
                    break;
                default:
                    factor = 1.0;
            }
            tv = new TarifaVehiculo(tipoVehiculo.name(), factor, null);
            tarifaVehiculoDAO.guardarOTActualizar(tv);
        }
        return tv;
    }

    public double obtenerFactorPorTipo(UsuarioVehiculo.TipoVehiculo tipoVehiculo) {
        TarifaVehiculo tv = obtenerTarifaVehiculo(tipoVehiculo);
        return tv != null ? tv.getFactor() : 1.0;
    }

    public Double obtenerTarifaMensual(UsuarioVehiculo.TipoVehiculo tipoVehiculo) {
        TarifaVehiculo tv = obtenerTarifaVehiculo(tipoVehiculo);
        return tv != null ? tv.getPrecioMensual() : null;
    }

    public boolean guardarTarifaVehiculo(TarifaVehiculo tarifaVehiculo) {
        return tarifaVehiculoDAO.guardarOTActualizar(tarifaVehiculo);
    }

}
