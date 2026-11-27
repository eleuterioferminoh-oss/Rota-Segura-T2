package com.rotasegura.model;

import com.rotasegura.exception.VeiculoInvalidoException;

public class SUV extends Veiculo {

    private static final long serialVersionUID = 1L;

    private static final double DIARIA_BASE = 249.90;
    private static final double SEGURO_DIARIO = 49.00;
    private static final double TAXA_MANUTENCAO = 75.00;

    public SUV(String placa, String marca, String modelo, int ano, double quilometragem)
            throws VeiculoInvalidoException {
        super(placa, marca, modelo, ano, quilometragem);
    }

    /**
     * Diaria de SUV:
     * - +15% para modelos com ate 2 anos
     * - -15% para modelos com 7 anos ou mais
     */
    
    @Override
    public double calcularDiaria() {
        int idade = java.time.Year.now().getValue() - getAno();
        if (idade <= 2) {
            return DIARIA_BASE * 1.15;
        } else if (idade >= 7) {
            return DIARIA_BASE * 0.85;
        }
        return DIARIA_BASE;
    }

    @Override
    public double calcularSeguro() {
        // Seguro mais alto devido ao valor elevado do bem
        return SEGURO_DIARIO;
    }

    @Override
    public double calcularManutencao() {
        return TAXA_MANUTENCAO + (getQuilometragem() * 0.02);
    }

    @Override
    public String getCategoria() {
        return "SUV";
    }
}
