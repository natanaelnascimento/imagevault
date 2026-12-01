# ImageVault

Aplicativo desktop em Java Swing para inserir, consultar e atualizar imagens no PostgreSQL. O formulário é montado com as colunas da tabela escolhida. A cópia original, de Natanael Santos do Nascimento, tem um JAR de agosto de 2014.

## Compilar e executar

Use JDK 17, Maven 3.9 e um ambiente gráfico.

```sh
mvn clean package
java -jar target/imagevault.jar
```

## Inserir em uma tabela existente

![Formulário de inclusão montado com as colunas de uma tabela de exemplo](docs/destino-postgresql.png)

1. Abra **Inserir Imagens** e clique em **Configurar banco…**.
2. Informe a conexão e os nomes exatos do esquema e da tabela. Clique em **Ler colunas**.
3. Se houver mais de uma coluna gravável do tipo `bytea`, selecione a que vai receber a imagem. O aplicativo escolhe automaticamente quando há uma só.
4. Selecione o arquivo de imagem e preencha os campos da tabela. Use **Valor** para informar um conteúdo, **Padrão** para deixar o preenchimento a cargo do PostgreSQL e **Nulo** para gravar `NULL` quando a coluna permitir.
5. Confira o destino no rodapé e clique em **Inserir**. A imagem selecionada é convertida para JPEG.

Campos marcados com `*` são obrigatórios. Colunas de identidade, autoincremento e geração automática são preenchidas pelo banco. A interface oferece **Sim** e **Não** para booleanos. Para os demais tipos, informe um valor no formato aceito pelo PostgreSQL, como `2026-11-30` para uma data, `{"origem":"demo"}` para JSON ou `\x0102` para outro campo `bytea`.

## Consultar e atualizar

A consulta busca o texto nos campos não binários e exibe a primeira imagem encontrada com os valores do registro. Com a busca vazia, exibe a primeira imagem disponível. A atualização exige chave primária, simples ou composta. Após buscar o registro, você pode substituir a imagem, alterar os campos editáveis ou mantê-los com a opção **Manter**.

O aplicativo mantém os dados de conexão em memória durante a sessão. Para uma conexão remota com certificado confiável, use o modo SSL `verify-full`.

## Testar com um banco de demonstração

Execute [o esquema de exemplo](examples/esquema.sql) em um PostgreSQL de teste. Comece com o esquema `midia` e a tabela `catalogo`. Selecione a [imagem de demonstração](examples/imagem-teste-ui.png) e use `Paisagem de demonstração` como título. A coluna `conteudo` recebe a imagem. As demais incluem título, prioridade, publicação, data de captura e detalhes em JSON.

A tabela `midia.galeria`, no mesmo script, mostra como o formulário muda para um conjunto diferente de colunas.

## Licença

O código e os recursos originais são distribuídos sob a [licença Apache 2.0](LICENSE). Consulte o [NOTICE](NOTICE) para as atribuições e as licenças dos componentes incluídos no JAR.
