# investment-utility

[![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](https://www.apache.org/licenses/LICENSE-2.0)

## Introduction
`investment-utility` is a Java 21 library and command line tool for personal investment bookkeeping and analysis.

It currently provides:
* **Market quotes** – fetches quote metrics of securities, such as company name, latest market price, trailing P/E and dividend yield, from Yahoo Finance. The latest market price can also be converted to a configured report currency.
  London prices quoted in pence (`GBp`) are converted from pounds before the euro conversion. The same applies to other Yahoo minor units such as `ZAc` and `ILA`.
* **FX rates** – fetches foreign exchange rates published by the European Central Bank (ECB).
* **Command line interface** – the `quotes` command prints the quote metrics of the given ticker symbols as a table, optionally sorted by one of the metrics. The `settlement` command calculates the settlement amount of a trade.

## Example
Print the name, latest market price, trailing P/E and dividend yield of Apple and Pfizer, sorted by trailing P/E:
```bash
mvn -q compile exec:java \
  -Dexec.mainClass=io.github.rxue.investmentutility.cli.Main \
  -Dexec.args="quotes COMPANY_NAME,REGULAR_MARKET_PRICE,TRAILING_PE,DIVIDEND_YIELD AAPL,PFE --sort-by TRAILING_PE"
```
Output:
```
Name         Latest market price  Trailing P/E  Dividend yield
Pfizer Inc.  28.34 USD            37.28         6.06%
Apple Inc.   342.14 USD           39.24         0.32%
Fetched in 0.943 seconds
```
The ticker symbols can also be given as a path to a csv file, e.g. `tickers.csv`. They are fetched one after another; concurrent fetching is not supported.

### Settlement amount
The `settlement` command calculates the amount to pay or to receive for a trade, including the transaction charge:
```bash
mvn -q compile exec:java \
  -Dexec.mainClass=io.github.rxue.investmentutility.cli.Main \
  -Dexec.args="settlement"
```
It asks for the values one by one. For example, when buying 10 shares:
```
Price per share: 10.10
Share amount (negative when selling): 10
Transaction charge: 4.95
Amount to pay: 105.95
```
When selling, give the share amount as a negative number. With `-10` in the example above, the last line is:
```
Amount to receive: 96.05
```
