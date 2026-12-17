package tr.edu.sakarya.bil002.dto;

/**
 * Hesap özeti (TDD özelliği): GET /api/accounts/{accountNumber}/summary yanıtı.
 *
 * @param accountNumber    hesap numarası
 * @param totalDeposited   başarılı DEPOSIT işlemlerinin toplamı
 * @param totalWithdrawn   başarılı WITHDRAWAL işlemlerinin toplamı
 * @param transactionCount hesaba ait tüm işlem kayıtlarının sayısı
 */
public record AccountSummary(String accountNumber, double totalDeposited, double totalWithdrawn,
                             int transactionCount) {
}
