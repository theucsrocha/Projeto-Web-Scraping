import groovyx.net.http.HttpBuilder
import java.nio.file.Files
import java.nio.file.Paths
import java.time.LocalDate
import java.time.format.DateTimeFormatter

def crawler = HttpBuilder.configure {
    request.uri = 'https://www.gov.br/ans/pt-br'
    request.headers['User-Agent'] = 'Mozilla/5.0'
}

//Pegar o link do Prestador
String urlPrestador = crawler.get {
    response.success { from, html ->

        def elementoLink = html.select('a:contains(Espaço do Prestador de Serviços de Saúde)').first()

        if (elementoLink) {
            return elementoLink.attr('href')
        } else {
            println "Botão 'Prestadores' não encontrado na Home."
            return null
        }
    }
}

println " URL encontrada: $urlPrestador"


if (!urlPrestador) {
    println "Abortando: Não temos um link válido para continuar."
    return
}

//  Navegar para o TISS
String urlPaginaTISS = crawler.get {

    if (urlPrestador.startsWith('http')) {
        request.uri = urlPrestador
    } else {
        request.uri.path = urlPrestador
    }

    response.success { from, html ->
        def servicoSelecionado = html.select('a:contains(TISS - Padrão para Troca de Informação de Saúde Suplementar)').first()

        if (servicoSelecionado) {
            return servicoSelecionado.attr('href')
        } else {
            println " Serviço TISS não encontrado na página do prestador."
            return null
        }
    }
}

println "URL Final do TISS: $urlPaginaTISS"

String urlTabelaTISS = crawler.get{
    if (urlPaginaTISS.startsWith('http')) {
        request.uri = urlPaginaTISS
    } else {
        request.uri.path = urlPaginaTISS
    }
    response.success {from,html ->
        def padraoLink = html.select('a:contains(Clique aqui para acessar todas as versões dos Componentes)')
        if (padraoLink) {
            return padraoLink.attr('href')
        } else {
            println "Link para tabela nao encontrada"
            return null
        }
    }
}
println(urlTabelaTISS)

crawler.get {
    if (urlTabelaTISS.startsWith('http')) {
        request.uri = urlTabelaTISS
    } else {
        request.uri.path = urlTabelaTISS
    }

    response.success { from, html ->
        // 1. Primeiro, pegamos todas as linhas da tabela
        def linhas = html.select('table tr')

        linhas.each { linha ->

            def colunas = linha.select('td')


            if (colunas.size() >= 3) {
                String competencia = colunas[0].text().trim()
                String publicacao     = colunas[1].text().trim()
                String inicioVigencia       = colunas[2].text().trim()

                int ano = inicioVigencia.find(/\d{4}/).toInteger()
                
                if(ano >= 2026){
                println " Competencia: [$competencia] | Publicação: $publicacao | Início de Vigência: $inicioVigencia"
                }


            }
        }
    }
}

