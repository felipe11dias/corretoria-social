# ADR-009: Fotos em storage compatível com S3, atrás de uma porta

| Campo | Valor |
|---|---|
| **Status** | Aceita |
| **Data** | 31/07/2026 |
| **Decisor** | Felipe Dias Mac Dowell |

## Contexto

Cada anúncio tem até 20 fotos de até 5 MB. Guardá-las no banco ou no disco da aplicação dificultaria cópia de segurança
e uso de mais de uma instância. O catálogo é público, então a foto também é.

## Decisão

- As fotos ficam em **storage compatível com S3**: MinIO em desenvolvimento, serviço gerenciado em produção.
- O service depende da porta `StorageService`. Só `S3StorageService` conhece o SDK.
- O envio passa pela API, em `multipart`, uma foto por vez. São aceitos JPEG, PNG e WebP.
- O banco guarda **a chave** (`storage_key`). A URL é montada na resposta, com `STORAGE_PUBLIC_BASE_URL`.
- O navegador baixa a foto **direto do storage**. A leitura do *bucket* é anônima, e o nome do arquivo é aleatório.

## Alternativas descartadas

- **Guardar só URLs externas.** A foto poderia sumir ou mudar sem controle da plataforma.
- **Disco ou volume local.** Prende os arquivos a uma instância.
- **Envio direto do navegador com URL assinada.**† Alivia a API, mas a validação passaria a ocorrer depois do envio.

## Consequências

**Ganhos**
- Trocar de provedor é mudar configuração.
- A API não gasta banda para mostrar fotos.

**Custos**
- Banco e storage **não têm transação comum**. Se a gravação falhar depois do envio, o arquivo fica sem dono.
- **Excluir a conta apaga os registros das fotos, mas não os arquivos.**
- A foto de um anúncio pausado continua acessível a quem tem a URL.
- Há um só tamanho de foto, sem miniatura.
- O tipo é conferido pelo que o cliente declara, não pelo conteúdo do arquivo.

**Ações**
- Apagar os arquivos ao excluir a conta e prever limpeza dos que ficaram sem dono.

## Fontes

- [`StorageService`](../../src/main/java/com/corretoria/service/StorageService.java), [`S3StorageService`](../../src/main/java/com/corretoria/service/S3StorageService.java) e
  [`PhotoContent`](../../src/main/java/com/corretoria/vo/shared/PhotoContent.java)
- [requisitos da Fase 2](../requisitos/requisitos-corretoria-v2_0.md), seção 11, decisão 7

## Histórico

- **30/12/2026:** registrada como Aceita, a partir do código e dos relatórios.
