package cl.lowcost.ufs.catalog.Models;

public enum States {
    AVAILABLE,
    UNAVAILABLE,
    ON_PRODUCTION,
    PRE_SALE,
    ON_SALE,
    DELETED;

    // Se puede agregar al carrito y comprar
    public boolean isPurchasable() {
        return this == AVAILABLE || this == ON_SALE || this == PRE_SALE;
    }

    // Exige stock y lo descuenta al comprar (la preventa no maneja stock)
    public boolean needsStock() {
        return this == AVAILABLE || this == ON_SALE;
    }
}
