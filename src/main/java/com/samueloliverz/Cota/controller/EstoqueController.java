package com.samueloliverz.Cota.controller;

import com.samueloliverz.Cota.dto.ProdutoPlanilhaResponse;
import com.samueloliverz.Cota.enums.Setor;
import com.samueloliverz.Cota.service.EstoquePlanilhaService;
import com.samueloliverz.Cota.service.UsuarioLogadoService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/estoque")
@RequiredArgsConstructor
public class EstoqueController {

    private final EstoquePlanilhaService estoque;
    private final UsuarioLogadoService usuarioLogado;

    @GetMapping("/produtos")
    public List<ProdutoPlanilhaResponse> buscar(@RequestParam String busca) throws IOException {
        // Por enquanto só existe a planilha da hidráulica; a pneumática entra aqui quando a dela estiver pronta
        if (usuarioLogado.get().getSetor() != Setor.HIDRAULICA) {
            return List.of();
        }
        return estoque.buscarProdutos(busca);
    }
}