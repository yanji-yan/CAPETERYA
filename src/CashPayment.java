// INTERFACE: CashPayment keeps the promise of PaymentMethod (implements). It writes the real code for isEnough() and getChange()
class CashPayment implements PaymentMethod {
    private double cash;

    public CashPayment(double cash) {
        this.cash = cash;
    }

    @Override
    public boolean isEnough(double total) {
        return cash >= total;
    }

    @Override
    public double getChange(double total) {
        return cash - total;
    }
}

