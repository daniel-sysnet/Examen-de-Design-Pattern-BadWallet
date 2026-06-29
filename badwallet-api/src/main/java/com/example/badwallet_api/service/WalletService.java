package com.example.badwallet_api.service;

import com.example.badwallet_api.client.PaymentServiceClient;
import com.example.badwallet_api.dto.*;
import com.example.badwallet_api.entity.Transaction;
import com.example.badwallet_api.entity.Wallet;
import com.example.badwallet_api.repository.TransactionRepository;
import com.example.badwallet_api.repository.WalletRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class WalletService {

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private PaymentServiceClient paymentServiceClient;

    private static final BigDecimal WITHDRAWAL_FEE_RATE = new BigDecimal("0.01");
    private static final BigDecimal WITHDRAWAL_FEE_CAP = new BigDecimal("5000");

    /**
     * 1.1 Seeder la base de données badwallet-api.
     * Crée les wallets + leurs transactions, puis délègue à payment-service
     * la création des factures d'exemple pour chaque wallet (au lieu de tout
     * faire localement comme avant).
     */
    @Transactional
    public void seedDatabase(int numWallets, int eventsPerWallet) {
        for (int i = 0; i < numWallets; i++) {
            Wallet wallet = new Wallet();
            wallet.setPhoneNumber("+221770000" + String.format("%03d", i + 1));
            wallet.setEmail("user" + (i + 1) + "@example.com");
            wallet.setInitialBalance(new BigDecimal("100000"));
            wallet.setCode("WLT-" + String.format("%07d", i + 1));
            wallet.setCurrency("XOF");
            wallet.setBalance(new BigDecimal("100000"));

            Wallet savedWallet = walletRepository.save(wallet);

            // Créer des événements de transaction
            for (int j = 0; j < eventsPerWallet; j++) {
                Transaction transaction = new Transaction();
                transaction.setWalletId(savedWallet.getId());
                transaction.setType(Transaction.TransactionType.DEPOSIT);
                transaction.setAmount(new BigDecimal("1000"));
                transaction.setBalanceAfter(wallet.getBalance());
                transaction.setPaymentMethod(Transaction.PaymentMethod.CREDIT_CARD);
                transaction.setDescription("Seed event " + (j + 1));
                transactionRepository.save(transaction);
            }

            // Les factures ne sont plus créées localement : on délègue à payment-service.
            paymentServiceClient.seedFacturesForWallet(savedWallet.getCode());
        }
    }

    @Transactional
    public WalletResponse createWallet(CreateWalletRequest request) {
        Wallet wallet = new Wallet();
        wallet.setPhoneNumber(request.getPhoneNumber());
        wallet.setEmail(request.getEmail());
        wallet.setInitialBalance(request.getInitialBalance());
        wallet.setCode(request.getCode());
        wallet.setCurrency(request.getCurrency());
        wallet.setBalance(request.getInitialBalance());

        Wallet savedWallet = walletRepository.save(wallet);

        Transaction transaction = new Transaction();
        transaction.setWalletId(savedWallet.getId());
        transaction.setType(Transaction.TransactionType.DEPOSIT);
        transaction.setAmount(request.getInitialBalance());
        transaction.setBalanceAfter(request.getInitialBalance());
        transaction.setPaymentMethod(Transaction.PaymentMethod.WALLET_TARGET);
        transaction.setDescription("Wallet initialization");
        transactionRepository.save(transaction);

        return convertToResponse(savedWallet);
    }

    public Page<WalletResponse> listWallets(Pageable pageable) {
        return walletRepository.findAll(pageable)
                .map(this::convertToResponse);
    }

    public WalletResponse getWalletByPhoneNumber(String phoneNumber) {
        Wallet wallet = walletRepository.findByPhoneNumber(phoneNumber)
                .orElseThrow(() -> new RuntimeException("Portefeuille non trouvé"));
        return convertToResponse(wallet);
    }

    public BigDecimal getBalance(String phoneNumber) {
        Wallet wallet = walletRepository.findByPhoneNumber(phoneNumber)
                .orElseThrow(() -> new RuntimeException("Portefeuille non trouvé"));
        return wallet.getBalance();
    }

    @Transactional
    public TransactionResponse deposit(Long walletId, DepositRequest request) {
        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new RuntimeException("Portefeuille non trouvé"));

        BigDecimal newBalance = wallet.getBalance().add(request.getAmount());
        wallet.setBalance(newBalance);
        walletRepository.save(wallet);

        Transaction transaction = new Transaction();
        transaction.setWalletId(wallet.getId());
        transaction.setType(Transaction.TransactionType.DEPOSIT);
        transaction.setAmount(request.getAmount());
        transaction.setBalanceAfter(newBalance);
        transaction.setPaymentMethod(Transaction.PaymentMethod.valueOf(request.getPaymentMethod()));
        transaction.setDescription("Dépôt de " + request.getAmount() + " " + wallet.getCurrency());

        Transaction savedTransaction = transactionRepository.save(transaction);
        return convertTransactionToResponse(savedTransaction);
    }

    @Transactional
    public TransactionResponse withdraw(WithdrawRequest request) {
        Wallet wallet = walletRepository.findByPhoneNumber(request.getPhoneNumber())
                .orElseThrow(() -> new RuntimeException("Portefeuille non trouvé"));

        // Frais: 1% du montant, plafonnés à 5000 CFA
        BigDecimal fee = request.getAmount().multiply(WITHDRAWAL_FEE_RATE);
        if (fee.compareTo(WITHDRAWAL_FEE_CAP) > 0) {
            fee = WITHDRAWAL_FEE_CAP;
        }

        BigDecimal totalDeduction = request.getAmount().add(fee);

        if (wallet.getBalance().compareTo(totalDeduction) < 0) {
            throw new RuntimeException("Solde insuffisant");
        }

        BigDecimal newBalance = wallet.getBalance().subtract(totalDeduction);
        wallet.setBalance(newBalance);
        walletRepository.save(wallet);

        Transaction transaction = new Transaction();
        transaction.setWalletId(wallet.getId());
        transaction.setType(Transaction.TransactionType.WITHDRAW);
        transaction.setAmount(totalDeduction);
        transaction.setBalanceAfter(newBalance);
        transaction.setDescription("Retrait de " + request.getAmount() + " " + wallet.getCurrency() + " (frais: " + fee + ")");

        Transaction savedTransaction = transactionRepository.save(transaction);
        return convertTransactionToResponse(savedTransaction);
    }

    @Transactional
    public TransactionResponse transfer(TransferRequest request) {
        Wallet sender = walletRepository.findByPhoneNumber(request.getSenderPhone())
                .orElseThrow(() -> new RuntimeException("Portefeuille non trouvé"));
        Wallet receiver = walletRepository.findByPhoneNumber(request.getReceiverPhone())
                .orElseThrow(() -> new RuntimeException("Portefeuille non trouvé"));

        if (sender.getBalance().compareTo(request.getAmount()) < 0) {
            throw new RuntimeException("Solde insuffisant");
        }

        BigDecimal senderNewBalance = sender.getBalance().subtract(request.getAmount());
        sender.setBalance(senderNewBalance);
        walletRepository.save(sender);

        BigDecimal receiverNewBalance = receiver.getBalance().add(request.getAmount());
        receiver.setBalance(receiverNewBalance);
        walletRepository.save(receiver);

        Transaction senderTransaction = new Transaction();
        senderTransaction.setWalletId(sender.getId());
        senderTransaction.setType(Transaction.TransactionType.TRANSFER);
        senderTransaction.setAmount(request.getAmount());
        senderTransaction.setBalanceAfter(senderNewBalance);
        senderTransaction.setReceiverPhone(request.getReceiverPhone());
        senderTransaction.setDescription("Transfert de " + request.getAmount() + " vers " + request.getReceiverPhone());

        Transaction savedSenderTransaction = transactionRepository.save(senderTransaction);

        Transaction receiverTransaction = new Transaction();
        receiverTransaction.setWalletId(receiver.getId());
        receiverTransaction.setType(Transaction.TransactionType.TRANSFER);
        receiverTransaction.setAmount(request.getAmount());
        receiverTransaction.setBalanceAfter(receiverNewBalance);
        receiverTransaction.setReceiverPhone(request.getSenderPhone());
        receiverTransaction.setDescription("Réception de " + request.getAmount() + " de " + request.getSenderPhone());

        transactionRepository.save(receiverTransaction);

        return convertTransactionToResponse(savedSenderTransaction);
    }

    /**
     * 1.9 Payer une facture du mois en cours (ISM, WOYAFAL) via payment-service.
     * Le montant reste fourni par l'appelant (comme dans le sujet), mais on pourrait
     * aussi le valider auprès de payment-service si on voulait aller plus loin.
     */
    @Transactional
    public TransactionResponse pay(PaymentRequest request) {
        Wallet wallet = walletRepository.findByPhoneNumber(request.getPhoneNumber())
                .orElseThrow(() -> new RuntimeException("Portefeuille non trouvé"));

        if (wallet.getBalance().compareTo(request.getAmount()) < 0) {
            throw new RuntimeException("Solde insuffisant");
        }

        BigDecimal newBalance = wallet.getBalance().subtract(request.getAmount());
        wallet.setBalance(newBalance);
        walletRepository.save(wallet);

        Transaction transaction = new Transaction();
        transaction.setWalletId(wallet.getId());
        transaction.setType(Transaction.TransactionType.PAYMENT);
        transaction.setAmount(request.getAmount());
        transaction.setBalanceAfter(newBalance);
        transaction.setServiceName(request.getServiceName());
        transaction.setDescription("Paiement de facture " + request.getServiceName() + " de " + request.getAmount());

        Transaction savedTransaction = transactionRepository.save(transaction);
        return convertTransactionToResponse(savedTransaction);
    }

    /**
     * 1.10 Payer des factures spécifiques.
     * CORRIGÉ : le montant total n'est plus simulé (1000 par facture) mais
     * récupéré réellement auprès de payment-service via PaymentServiceClient,
     * puis chaque facture est marquée comme payée côté payment-service.
     */
    @Transactional
    public TransactionResponse payFactures(FacturePaymentRequest request) {
        Wallet wallet = walletRepository.findByPhoneNumber(request.getPhoneNumber())
                .orElseThrow(() -> new RuntimeException("Portefeuille non trouvé"));

        BigDecimal totalAmount = BigDecimal.ZERO;
        for (String factureRef : request.getFactureReferences()) {
            FactureResponse facture = paymentServiceClient.getFactureByReference(factureRef);
            totalAmount = totalAmount.add(facture.getMontant());
        }

        if (wallet.getBalance().compareTo(totalAmount) < 0) {
            throw new RuntimeException("Solde insuffisant");
        }

        BigDecimal newBalance = wallet.getBalance().subtract(totalAmount);
        wallet.setBalance(newBalance);
        walletRepository.save(wallet);

        Transaction transaction = new Transaction();
        transaction.setWalletId(wallet.getId());
        transaction.setType(Transaction.TransactionType.FACTURE_PAYMENT);
        transaction.setAmount(totalAmount);
        transaction.setBalanceAfter(newBalance);
        transaction.setServiceName(request.getServiceName());
        transaction.setFactureReference(String.join(", ", request.getFactureReferences()));
        transaction.setDescription("Paiement de factures " + request.getServiceName() + ": " + String.join(", ", request.getFactureReferences()));

        Transaction savedTransaction = transactionRepository.save(transaction);

        // Marquer chaque facture comme payée côté payment-service
        for (String factureRef : request.getFactureReferences()) {
            paymentServiceClient.markFactureAsPaid(factureRef);
        }

        return convertTransactionToResponse(savedTransaction);
    }

    public List<TransactionResponse> getTransactionHistory(String phoneNumber) {
        Wallet wallet = walletRepository.findByPhoneNumber(phoneNumber)
                .orElseThrow(() -> new RuntimeException("Portefeuille non trouvé"));

        List<Transaction> transactions = transactionRepository.findByWalletIdOrderByCreatedAtDesc(wallet.getId());
        return transactions.stream()
                .map(this::convertTransactionToResponse)
                .collect(Collectors.toList());
    }

    private WalletResponse convertToResponse(Wallet wallet) {
        return new WalletResponse(
                wallet.getId(),
                wallet.getPhoneNumber(),
                wallet.getEmail(),
                wallet.getBalance(),
                wallet.getInitialBalance(),
                wallet.getCode(),
                wallet.getCurrency(),
                wallet.getCreatedAt(),
                wallet.getUpdatedAt()
        );
    }

    private TransactionResponse convertTransactionToResponse(Transaction transaction) {
        return new TransactionResponse(
                transaction.getId(),
                transaction.getWalletId(),
                transaction.getType().toString(),
                transaction.getAmount(),
                transaction.getBalanceAfter(),
                transaction.getPaymentMethod() != null ? transaction.getPaymentMethod().toString() : null,
                transaction.getReceiverPhone(),
                transaction.getServiceName(),
                transaction.getFactureReference(),
                transaction.getDescription(),
                transaction.getCreatedAt()
        );
    }
}
