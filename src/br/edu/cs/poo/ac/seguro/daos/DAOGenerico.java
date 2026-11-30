package br.edu.cs.poo.ac.seguro.daos;

import java.io.Serializable;

import br.edu.cesarschool.next.oo.persistenciaobjetos.CadastroObjetos;
import br.edu.cs.poo.ac.seguro.entidades.Registro;

public abstract class DAOGenerico<T extends Registro> {
    private CadastroObjetos cadastro;

    public DAOGenerico() {
        Class classe = getClasseEntidade();
        if (classe != null) {
            cadastro = new CadastroObjetos(classe);
        }
    }

    public abstract Class getClasseEntidade();

    @SuppressWarnings("unchecked")
    public T buscar(String id) {
        return (T) cadastro.buscar(id);
    }

    public boolean incluir(Registro reg) {
        if (buscar(reg.getIdUnico()) != null) {
            return false;
        }
        cadastro.incluir(reg, reg.getIdUnico());
        return true;
    }

    public boolean alterar(Registro reg) {
        if (buscar(reg.getIdUnico()) == null) {
            return false;
        }
        cadastro.alterar(reg, reg.getIdUnico());
        return true;
    }

    public boolean excluir(String id) {
        if (buscar(id) == null) {
            return false;
        }
        cadastro.excluir(id);
        return true;
    }

    public Registro[] buscarTodos() {
        Serializable[] todos = cadastro.buscarTodos();
        if (todos == null) {
            return new Registro[0];
        }
        Registro[] regs = new Registro[todos.length];
        for (int i = 0; i < todos.length; i++) {
            regs[i] = (Registro) todos[i];
        }
        return regs;
    }
}