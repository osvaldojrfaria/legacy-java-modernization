package io.github.osvaldojrfaria.billing.service;

import io.github.osvaldojrfaria.billing.dto.InvoiceDTO;
import io.github.osvaldojrfaria.billing.dto.LineDTO;
import io.github.osvaldojrfaria.billing.dto.OverdueDTO;
import io.github.osvaldojrfaria.billing.dto.PaymentDTO;
import io.github.osvaldojrfaria.billing.model.Customer;
import io.github.osvaldojrfaria.billing.model.Invoice;
import io.github.osvaldojrfaria.billing.model.InvoiceLine;
import io.github.osvaldojrfaria.billing.model.Payment;
import io.github.osvaldojrfaria.billing.repository.InvoiceRepository;
import io.github.osvaldojrfaria.billing.util.DateUtil;
import io.github.osvaldojrfaria.billing.util.MoneyUtil;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InvoiceService {

    private static final int DAYS_TO_PAY = 30;

    @Autowired
    private InvoiceRepository invoiceRepository;

    @Autowired
    private CustomerService customerService;

    @Autowired
    private RateService rateService;

    public InvoiceDTO find(Long id) {
        return toDTO(load(id));
    }

    /** The same invoice with its total in another currency, at today's rate. */
    public InvoiceDTO findIn(Long id, String currency) {
        InvoiceDTO dto = find(id);
        double rate = rateService.toUsd(currency);
        dto.setTotal(MoneyUtil.round(dto.getTotalUsd() / rate));
        dto.setCurrency(currency);
        dto.setExchangeRate(rate);
        dto.setNet(null);
        dto.setTax(null);
        dto.setPaid(null);
        dto.setBalance(null);
        dto.setLines(null);
        dto.setPayments(null);
        return dto;
    }

    public List<InvoiceDTO> statement(Long customerId, String from, String to) {
        customerService.load(customerId);
        List<InvoiceDTO> result = new ArrayList<InvoiceDTO>();
        for (Invoice invoice : invoiceRepository.findByCustomerIdAndIssueDateBetweenOrderByIssueDateAscIdAsc(
                customerId, DateUtil.parse(from), DateUtil.parse(to))) {
            InvoiceDTO dto = toDTO(invoice);
            dto.setLines(null);
            dto.setPayments(null);
            result.add(dto);
        }
        return result;
    }

    @Transactional
    public InvoiceDTO create(InvoiceDTO dto) {
        Customer customer = customerService.load(dto.getCustomerId());
        Invoice invoice = new Invoice();
        invoice.setCustomer(customer);
        invoice.setCurrency(dto.getCurrency());
        invoice.setIssueDate(dto.getIssueDate());
        invoice.setDueDate(dto.getDueDate() != null ? dto.getDueDate() : DateUtil.addDays(dto.getIssueDate(), DAYS_TO_PAY));
        invoice.setStatus("OPEN");
        double net = 0;
        double tax = 0;
        for (LineDTO lineDTO : dto.getLines()) {
            InvoiceLine line = new InvoiceLine();
            line.setInvoice(invoice);
            line.setDescription(lineDTO.getDescription());
            line.setQuantity(lineDTO.getQuantity());
            line.setUnitPrice(lineDTO.getUnitPrice());
            line.setTaxRate(lineDTO.getTaxRate());
            invoice.getLines().add(line);
            net += line.getQuantity() * line.getUnitPrice();
            tax += MoneyUtil.round(line.getQuantity() * line.getUnitPrice() * line.getTaxRate() / 100);
        }
        invoice.setNet(MoneyUtil.round(net));
        invoice.setTax(MoneyUtil.round(tax));
        invoice.setTotal(MoneyUtil.round(net + tax));
        invoice.setExchangeRate(rateService.toUsd(dto.getCurrency()));
        invoice.setTotalUsd(MoneyUtil.round(invoice.getTotal() * invoice.getExchangeRate()));
        invoice.setNumber(String.format("INV-%05d", invoiceRepository.count() + 1));
        return toDTO(invoiceRepository.save(invoice));
    }

    @Transactional
    public InvoiceDTO pay(Long id, PaymentDTO dto) {
        Invoice invoice = load(id);
        if (!invoice.getStatus().equals("OPEN")) {
            throw new IllegalStateException("Invoice is " + invoice.getStatus());
        }
        double balance = MoneyUtil.round(invoice.getTotal() - paid(invoice));
        if (dto.getAmount() <= 0 || dto.getAmount() > balance) {
            throw new IllegalArgumentException("Amount must be between 0.01 and " + balance);
        }
        Payment payment = new Payment();
        payment.setInvoice(invoice);
        payment.setPaidOn(dto.getPaidOn());
        payment.setAmount(dto.getAmount());
        invoice.getPayments().add(payment);
        if (paid(invoice) == invoice.getTotal()) {
            invoice.setStatus("PAID");
        }
        return toDTO(invoiceRepository.save(invoice));
    }

    @Transactional
    public InvoiceDTO cancel(Long id) {
        Invoice invoice = load(id);
        if (!invoice.getStatus().equals("OPEN")) {
            throw new IllegalStateException("Invoice is " + invoice.getStatus());
        }
        if (!invoice.getPayments().isEmpty()) {
            throw new IllegalStateException("Invoice has payments");
        }
        invoice.setStatus("CANCELLED");
        return toDTO(invoiceRepository.save(invoice));
    }

    /** What each customer owes past the due date, by age, with a late fee of 2% plus 1% a month. */
    public List<OverdueDTO> overdue(String dateText) {
        Date date = DateUtil.parse(dateText);
        Map<Long, OverdueDTO> byCustomer = new TreeMap<Long, OverdueDTO>();
        for (Invoice invoice : invoiceRepository.findOverdue(date)) {
            Customer customer = invoice.getCustomer();
            OverdueDTO dto = byCustomer.get(customer.getId());
            if (dto == null) {
                dto = new OverdueDTO();
                dto.setCustomerId(customer.getId());
                dto.setCustomerName(customer.getName());
                byCustomer.put(customer.getId(), dto);
            }
            int days = DateUtil.daysBetween(invoice.getDueDate(), date);
            double balance = MoneyUtil.round((invoice.getTotal() - paid(invoice)) * invoice.getExchangeRate());
            if (days <= 30) {
                dto.setUpTo30(MoneyUtil.round(dto.getUpTo30() + balance));
            } else if (days <= 60) {
                dto.setUpTo60(MoneyUtil.round(dto.getUpTo60() + balance));
            } else if (days <= 90) {
                dto.setUpTo90(MoneyUtil.round(dto.getUpTo90() + balance));
            } else {
                dto.setOver90(MoneyUtil.round(dto.getOver90() + balance));
            }
            double fee = MoneyUtil.round(balance * 0.02 + balance * 0.01 * days / 30);
            dto.setInvoices(dto.getInvoices() + 1);
            dto.setLateFee(MoneyUtil.round(dto.getLateFee() + fee));
            dto.setTotal(MoneyUtil.round(dto.getTotal() + balance + fee));
        }
        return new ArrayList<OverdueDTO>(byCustomer.values());
    }

    private Invoice load(Long id) {
        Invoice invoice = invoiceRepository.findById(id).orElse(null);
        if (invoice == null) {
            throw new NotFoundException("Invoice not found: " + id);
        }
        return invoice;
    }

    private double paid(Invoice invoice) {
        double paid = 0;
        for (Payment payment : invoice.getPayments()) {
            paid += payment.getAmount();
        }
        return paid;
    }

    private InvoiceDTO toDTO(Invoice invoice) {
        InvoiceDTO dto = new InvoiceDTO();
        dto.setId(invoice.getId());
        dto.setNumber(invoice.getNumber());
        dto.setCustomerId(invoice.getCustomer().getId());
        dto.setCustomerName(invoice.getCustomer().getName());
        dto.setCurrency(invoice.getCurrency());
        dto.setIssueDate(invoice.getIssueDate());
        dto.setDueDate(invoice.getDueDate());
        dto.setStatus(invoice.getStatus());
        dto.setNet(invoice.getNet());
        dto.setTax(invoice.getTax());
        dto.setTotal(invoice.getTotal());
        dto.setExchangeRate(invoice.getExchangeRate());
        dto.setTotalUsd(invoice.getTotalUsd());
        dto.setPaid(MoneyUtil.round(paid(invoice)));
        dto.setBalance(MoneyUtil.round(invoice.getTotal() - paid(invoice)));
        List<LineDTO> lines = new ArrayList<LineDTO>();
        for (InvoiceLine line : invoice.getLines()) {
            LineDTO lineDTO = new LineDTO();
            lineDTO.setDescription(line.getDescription());
            lineDTO.setQuantity(line.getQuantity());
            lineDTO.setUnitPrice(line.getUnitPrice());
            lineDTO.setTaxRate(line.getTaxRate());
            lineDTO.setTotal(MoneyUtil.round(line.getQuantity() * line.getUnitPrice()));
            lines.add(lineDTO);
        }
        dto.setLines(lines);
        List<PaymentDTO> payments = new ArrayList<PaymentDTO>();
        for (Payment payment : invoice.getPayments()) {
            PaymentDTO paymentDTO = new PaymentDTO();
            paymentDTO.setPaidOn(payment.getPaidOn());
            paymentDTO.setAmount(payment.getAmount());
            payments.add(paymentDTO);
        }
        dto.setPayments(payments);
        return dto;
    }
}
