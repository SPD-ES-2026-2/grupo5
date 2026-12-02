/**
 * Documentos do MongoDB mapeados pelo Spring Data (ODM), um por coleção.
 *
 * <p>O {@code _id} de cada documento é o UUID do domínio. O alvará é o único relacionamento embutido
 * ({@link br.ufg.inf.canteiro.api.documento.AlvaraEmbutido} dentro de
 * {@link br.ufg.inf.canteiro.api.documento.ObraDocumento}); as demais relações são por referência (id do pai).</p>
 */
package br.ufg.inf.canteiro.api.documento;
