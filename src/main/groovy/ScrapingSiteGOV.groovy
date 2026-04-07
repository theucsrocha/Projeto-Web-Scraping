import groovyx.net.http.HttpBuilder
import java.nio.file.Files
import java.nio.file.Paths
import java.nio.file.StandardCopyOption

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

println "🔗 URL encontrada: $urlPrestador"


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
            println "⚠️ Serviço TISS não encontrado na página do prestador."
            return null
        }
    }
}

println "✅ URL Final do TISS: $urlPaginaTISS"

String urlPadraoTISS = crawler.get{
    if (urlPaginaTISS.startsWith('http')) {
        request.uri = urlPaginaTISS
    } else {
        request.uri.path = urlPaginaTISS
    }
    response.success {from,html ->
        def padraoLink = html.select('a:contains(Clique aqui para acessar a versão Março/2026)')
        if (padraoLink) {
            return padraoLink.attr('href')
        } else {
            println "Versão Março/2026 não encontrado na página do prestador."
            return null
        }
    }
}
println(urlPadraoTISS)

String urlDownloadZip = crawler.get {
    if (urlPadraoTISS.startsWith('http')) {
        request.uri = urlPadraoTISS
    } else {
        request.uri.path = urlPadraoTISS
    }

    response.success { from, html ->


        def linkElement = html.select('a:contains(Componente de Comunicação.)').first()

        if (linkElement) {

            return linkElement.attr('href')
        }
        return null
    }
}

println "📦 Link do ZIP encontrado: $urlDownloadZip"

if (urlDownloadZip) {
    println "⏳ Baixando arquivo para a pasta Downloads..."

    String homeUsuario = System.getProperty("user.home")
    def pastaDownloads = Paths.get(homeUsuario, "Downloads", "Componente_Comunicacao.zip")

    crawler.get {

        if (urlDownloadZip.startsWith('http')) {
            request.uri = urlDownloadZip
        } else {
            request.uri.path = urlDownloadZip
        }

        //AVISO: Estamos baixando um arquivo binário (ZIP)
        request.contentType = 'application/octet-stream'

        response.success { from, bytes ->
            // Salva o arquivo no destino
            Files.write(pastaDownloads, bytes as byte[])

            println "✅ SUCESSO! O arquivo está em: ${pastaDownloads.toAbsolutePath()}"
        }

        response.failure { from, body ->
            println "Erro no download. Status: ${from.statusCode}"
        }
    }
} else {
    println "URL de download não encontrada."
}