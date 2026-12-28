package br.com.elife.limite;

import jakarta.ws.rs.NameBinding;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Quantas chamadas cada visitante (IP) pode fazer. No método, vale só para ele; na classe, soma os demais métodos. */
@NameBinding
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
public @interface Limite {
    int max();

    int minutos();
}
