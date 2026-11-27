package br.edu.cs.poo.ac.seguro.mediators;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import br.edu.cs.poo.ac.seguro.daos.ApoliceDAO;
import br.edu.cs.poo.ac.seguro.daos.SinistroDAO;
import br.edu.cs.poo.ac.seguro.daos.VeiculoDAO;
import br.edu.cs.poo.ac.seguro.entidades.Apolice;
import br.edu.cs.poo.ac.seguro.entidades.Registro;
import br.edu.cs.poo.ac.seguro.entidades.Sinistro;
import br.edu.cs.poo.ac.seguro.entidades.TipoSinistro;
import br.edu.cs.poo.ac.seguro.entidades.Veiculo;
import br.edu.cs.poo.ac.seguro.excecoes.ExcecaoValidacaoDados;

public class SinistroMediator {
	private static SinistroMediator instancia;

	private VeiculoDAO daoVeiculo = new VeiculoDAO();
	private ApoliceDAO daoApolice = new ApoliceDAO();
	private SinistroDAO daoSinistro = new SinistroDAO();

	private SinistroMediator() {}

	public static SinistroMediator getInstancia() {
		if (instancia == null) {
			instancia = new SinistroMediator();
		}
		return instancia;
	}

	public String incluirSinistro(DadosSinistro dados, LocalDateTime dataHoraAtual) throws ExcecaoValidacaoDados {
		ExcecaoValidacaoDados ex = new ExcecaoValidacaoDados();
		if (dados == null) {
			ex.adicionarMensagem("Dados do sinistro devem ser informados");
			throw ex;
		}
		LocalDateTime atual = dataHoraAtual == null ? LocalDateTime.now() : dataHoraAtual;
		LocalDateTime dhSinistro = dados.getDataHoraSinistro();

		if (dhSinistro == null) {
			ex.adicionarMensagem("Data/hora do sinistro deve ser informada");
		} else if (!dhSinistro.isBefore(atual)) {
			ex.adicionarMensagem("Data/hora do sinistro deve ser menor que a data/hora atual");
		}

		Veiculo veiculo = null;
		if (StringUtils.ehNuloOuBranco(dados.getPlaca())) {
			ex.adicionarMensagem("Placa do Veículo deve ser informada");
		} else {
			veiculo = daoVeiculo.buscar(dados.getPlaca());
			if (veiculo == null) {
				ex.adicionarMensagem("Veículo não cadastrado");
			}
		}

		if (StringUtils.ehNuloOuBranco(dados.getUsuarioRegistro())) {
			ex.adicionarMensagem("Usuário do registro de sinistro deve ser informado");
		}
		if (dados.getValorSinistro() <= 0) {
			ex.adicionarMensagem("Valor do sinistro deve ser maior que zero");
		}
		TipoSinistro tipo = TipoSinistro.getTipoSinistro(dados.getCodigoTipoSinistro());
		if (tipo == null) {
			ex.adicionarMensagem("Código do tipo de sinistro inválido");
		}

		Apolice apolice = null;
		if (ex.getMensagens().isEmpty()) {
			apolice = buscarApoliceVigente(dados.getPlaca(), dhSinistro);
			if (apolice == null) {
				ex.adicionarMensagem("Não existe apólice vigente para o veículo");
			} else if (apolice.getValorMaximoSegurado() != null
					&& new BigDecimal(dados.getValorSinistro()).compareTo(apolice.getValorMaximoSegurado()) > 0) {
				ex.adicionarMensagem(
						"Valor do sinistro não pode ultrapassar o valor máximo segurado constante na apólice");
			}
		}
		if (!ex.getMensagens().isEmpty()) {
			throw ex;
		}

		int sequencial = proximoSequencial(apolice.getNumero());
		String numero = "S" + apolice.getNumero() + String.format("%03d", sequencial);
		Sinistro sinistro = new Sinistro(numero, veiculo, dhSinistro, atual, dados.getUsuarioRegistro(),
				new BigDecimal(dados.getValorSinistro()), tipo);
		sinistro.setNumeroApolice(apolice.getNumero());
		sinistro.setSequencial(sequencial);
		if (!daoSinistro.incluir(sinistro)) {
			ex.adicionarMensagem("Sinistro já existente");
			throw ex;
		}
		return numero;
	}

	private Apolice buscarApoliceVigente(String placa, LocalDateTime dhSinistro) {
		for (Registro r : daoApolice.buscarTodos()) {
			Apolice ap = (Apolice) r;
			if (ap.getVeiculo() == null || ap.getDataInicioVigencia() == null) {
				continue;
			}
			if (!placa.equals(ap.getVeiculo().getPlaca())) {
				continue;
			}
			LocalDateTime inicio = ap.getDataInicioVigencia().atStartOfDay();
			LocalDateTime fim = ap.getDataInicioVigencia().plusYears(1).atStartOfDay();
			if (!dhSinistro.isBefore(inicio) && dhSinistro.isBefore(fim)) {
				return ap;
			}
		}
		return null;
	}

	private int proximoSequencial(String numeroApolice) {
		List<Sinistro> lista = new ArrayList<>();
		for (Registro r : daoSinistro.buscarTodos()) {
			Sinistro s = (Sinistro) r;
			if (numeroApolice.equals(s.getNumeroApolice())) {
				lista.add(s);
			}
		}
		if (lista.isEmpty()) {
			return 1;
		}
		Collections.sort(lista, new ComparadorSinistroSequencial());
		return lista.get(lista.size() - 1).getSequencial() + 1;
	}
}