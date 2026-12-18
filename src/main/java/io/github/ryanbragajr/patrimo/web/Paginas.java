package io.github.ryanbragajr.patrimo.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * A interface em React é uma página só (o index.html que o Vite gera): quem abre /hoje ou o link do QR direto no
 * navegador recebe essa página, e o React Router mostra a tela certa. A lista é explícita, sem curinga: um curinga
 * poderia engolir /api ou o Swagger.
 */
@Configuration(proxyBeanMethods = false)
public class Paginas implements WebMvcConfigurer {

    /**
     * As rotas da interface, numa lista só: daqui saem o encaminhamento abaixo e a permissão no Permissoes (o HTML não
     * tem dado nenhum, os dados vêm da API). Uma tela nova entra aqui e já funciona nos dois.
     */
    public static final String[] ROTAS = {"/", "/entrar", "/hoje", "/acervo", "/acervo/{id}", "/a/{codigo}",
            "/movimentos", "/pessoas", "/valores", "/minhas-reservas", "/minha-conta"};

    @Override
    public void addViewControllers(ViewControllerRegistry registro) {
        for (String rota : ROTAS) {
            registro.addViewController(rota).setViewName("forward:/index.html");
        }
    }
}
