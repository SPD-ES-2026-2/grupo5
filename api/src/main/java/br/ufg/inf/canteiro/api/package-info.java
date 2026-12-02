/**
 * API RESTful do escritório: expõe o diário de obra sobre o MongoDB (Spring Data MongoDB como ODM)
 * e publica no Redis um evento de sincronização a cada escrita (origem {@code BD2}).
 *
 * <p>Camadas: {@code web} (controllers REST) → {@code servico} (regras de {@code comum}, exclusão lógica,
 * cascata, eventos) → {@code repositorio} (Spring Data) → {@code documento} (classes {@code @Document}).
 * {@code mapper} converte documentos ↔ DTOs de {@code comum}; {@code evento} publica no Redis com outbox;
 * {@code config} reúne relógio, conversões, índices e agendamento.</p>
 */
package br.ufg.inf.canteiro.api;
