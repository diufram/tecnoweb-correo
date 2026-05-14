package com.tecnoweb.correo.depositos;

import java.util.List;

public interface DepositoRepository {

    List<DepositoDTO> getAllDepositos();

    List<String[]> getAtrDepositos(String[] atributos, String atrs);

    DepositoDTO findDeposito(String id);

    DepositoDTO createDeposito(String comprobante, double monto, double saldo,String tipo_pago, String reserva_id);

    DepositoDTO updateDeposito(DepositoDTO deposito);

    boolean deleteDepositoById(String id);
}
