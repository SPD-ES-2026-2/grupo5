/**
 * Casos de uso do desktop. Cada service recebe a fachada {@code Repositorios} de {@code persistencia-orm} e um
 * {@link java.time.Clock}, trabalha com os DTOs de {@code comum} e não depende de JavaFX, o que permite testá-los
 * com um SQLite temporário. Os controllers só falam com os services, nunca com os repositórios.
 */
package br.ufg.inf.canteiro.desktop.service;
