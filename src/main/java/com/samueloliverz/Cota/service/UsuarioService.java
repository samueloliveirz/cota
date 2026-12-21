package com.samueloliverz.Cota.service;

import com.samueloliverz.Cota.dto.UsuarioRequest;
import com.samueloliverz.Cota.exception.RecursoNaoEncontradoException;
import com.samueloliverz.Cota.model.Usuario;
import com.samueloliverz.Cota.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final UsuarioLogadoService usuarioLogado;

    @Transactional
    public Usuario criar(UsuarioRequest dados) {
        if (repository.findByUsername(dados.username()).isPresent()) {
            throw new IllegalArgumentException("Já existe um usuário com esse nome");
        }

        Usuario usuario = new Usuario();
        usuario.setNome(dados.nome().trim());
        usuario.setUsername(dados.username());
        usuario.setSenha(passwordEncoder.encode(dados.senha()));
        usuario.setSetor(dados.setor());
        usuario.setRole(dados.role());
        return repository.save(usuario);
    }

    @Transactional
    public Usuario excluir(Long id) {
        Usuario usuario = repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário " + id + " não encontrado"));
        // Também garante que sempre sobra pelo menos um ADMIN: o que está excluindo
        if (usuario.getId().equals(usuarioLogado.get().getId())) {
            throw new IllegalArgumentException("Você não pode excluir o seu próprio usuário");
        }

        repository.delete(usuario);
        return usuario;
    }

    public List<Usuario> listarTodos() {
        return repository.findAll();
    }
}