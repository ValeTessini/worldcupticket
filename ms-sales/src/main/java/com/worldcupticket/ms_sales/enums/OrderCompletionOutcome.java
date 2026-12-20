package com.worldcupticket.ms_sales.enums;

/** Resultado de intentar completar una orden cuando llega un pago aprobado. */
public enum OrderCompletionOutcome {
    /** La orden se completo y se emitieron las entradas. */
    COMPLETED,
    /** La orden ya estaba completada (webhook duplicado): no hacer nada. */
    ALREADY_COMPLETED,
    /** La orden no cumple las reglas vigentes: quedo cancelada y el pago debe reembolsarse. */
    REJECTED_NEEDS_REFUND,
    /** Ya se rechazo y reembolso antes: un webhook duplicado no debe volver a reembolsar. */
    REJECTED_ALREADY_REFUNDED
}
