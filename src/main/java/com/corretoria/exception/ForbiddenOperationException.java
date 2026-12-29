package com.corretoria.exception;

/**
 * Operação não permitida pela regra de negócio — traduzida em {@code 403} com
 * {@code /problems/forbidden-operation}.
 *
 * <p>Distinta de {@code AccessDeniedException}, que significa "este recurso não é seu". Aqui
 * a operação é proibida <em>em si</em>: o caso do projeto é o autocadastro público
 * solicitando {@code ROLE_ADMIN}, tentativa de escalonamento de privilégio. Dois erros com o
 * mesmo {@code 403} e {@code type} diferente — que é exatamente o que o RFC 7807 resolve.
 */
public class ForbiddenOperationException extends RuntimeException {

    public ForbiddenOperationException(String message) {
        super(message);
    }

    public static ForbiddenOperationException selfRegistrationCannotGrantAdmin() {
        return new ForbiddenOperationException(
                "O autocadastro público não concede o papel ROLE_ADMIN");
    }

    public static ForbiddenOperationException realtorRoleRequired() {
        return new ForbiddenOperationException(
                "Apenas usuários com o papel ROLE_REALTOR publicam anúncios");
    }

    /**
     * Operação exclusiva do cliente.
     *
     * <p>Vale para busca salva, favorito, acompanhar corretor e avaliação: são as quatro
     * formas de o cliente marcar interesse, e nenhuma faz sentido para quem oferta.
     */
    public static ForbiddenOperationException customerRoleRequired() {
        return new ForbiddenOperationException(
                "Esta operação é exclusiva de usuários com o papel ROLE_CUSTOMER");
    }

    /**
     * Denúncia do próprio anúncio.
     *
     * <p>O corretor não precisa da fila de moderação para o que é dele: editar ou pausar o
     * anúncio é um endpoint que ele já tem.
     */
    public static ForbiddenOperationException cannotReportOwnListing() {
        return new ForbiddenOperationException(
                "Não faz sentido denunciar o próprio anúncio: edite-o ou mude a situação dele");
    }

    public static ForbiddenOperationException reportAlreadyDecided() {
        return new ForbiddenOperationException(
                "A denúncia já foi decidida e não volta para a fila: um problema que reaparece "
                        + "é uma denúncia nova");
    }

    public static ForbiddenOperationException reportDecisionMustBeFinal() {
        return new ForbiddenOperationException(
                "A decisão da denúncia é REVIEWED ou DISMISSED: OPEN é de onde ela parte");
    }

    /** Quem afirma que o dinheiro chegou é quem confere a conta, nunca quem diz que pagou. */
    public static ForbiddenOperationException onlyAdminConfirmsPayment() {
        return new ForbiddenOperationException(
                "A confirmação do pagamento é do administrador; você pode cancelar o pedido");
    }

    public static ForbiddenOperationException onlyAdminEndsPaidPeriod() {
        return new ForbiddenOperationException(
                "O período já está pago e vale até o fim: ele não renova sozinho. "
                        + "Para encerrar antes, fale com a administração");
    }

    public static ForbiddenOperationException paymentAlreadyDecided() {
        return new ForbiddenOperationException(
                "O pedido já foi concluído ou cancelado e não muda mais");
    }

    public static ForbiddenOperationException paymentCannotReturnToPending() {
        return new ForbiddenOperationException(
                "PENDING é o estado inicial do pedido, não um desfecho");
    }

    public static ForbiddenOperationException cannotFollowYourself() {
        return new ForbiddenOperationException("Não é possível acompanhar a si mesmo");
    }

    public static ForbiddenOperationException realtorCanOnlyProposeOwnListing() {
        return new ForbiddenOperationException(
                "O corretor só propõe os próprios anúncios: para negociar o anúncio de "
                        + "outro corretor, é preciso ser cliente");
    }

    /** Aceitar e recusar são de quem recebeu a proposta, nunca de quem a fez. */
    public static ForbiddenOperationException onlyCounterpartyCanDecide() {
        return new ForbiddenOperationException(
                "Aceitar ou recusar é da contraparte; quem propôs pode retirar");
    }

    public static ForbiddenOperationException onlyInitiatorCanWithdraw() {
        return new ForbiddenOperationException(
                "Retirar a proposta é de quem a fez; a contraparte aceita ou recusa");
    }

    /**
     * Consulta de anúncio fora do ar por quem não é o dono.
     *
     * <p>Anúncio pausado, removido ou concluído saiu do catálogo por decisão do corretor;
     * deixar qualquer visitante listá-lo pelo filtro de situação anularia essa decisão.
     */
    public static ForbiddenOperationException nonActiveSearchRequiresOwnership() {
        return new ForbiddenOperationException(
                "Buscar anúncios com situação diferente de ACTIVE exige ser o corretor dono "
                        + "(filtro realtorId) ou ter o papel ROLE_ADMIN");
    }
}
