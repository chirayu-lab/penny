# Penny 

**A modern personal finance tracker built with JavaFX and SQLite.**

Penny is a desktop application designed to help users manage their personal finances, track transactions, monitor budgets and understand their spending through a clean, modern interface.

## ✨ Features

### Dashboard
- Real-time account balance.
- Income and expense summaries.
- Current-month financial statistics.
- Recent transactions.
- Six-month income vs. expense chart.

### Transactions
- Add, edit and delete transactions.
- Search transactions.
- Filter by transaction type, category and date.
- Sort by date and amount.
- Track both income and expenses.

### Budgets
- Create and manage monthly category budgets.
- Monitor spending against budget limits.
- View remaining budget.
- Visual spending progress indicators.
- Prevent duplicate budgets for the same category and month.

### Settings
- Persistent application preferences.
- INR currency as the default.
- Dark and light themes.
- Application information.
- Data management controls.

## 🎨 Interface

Penny features a refined desktop interface with:
- Graphite-inspired surfaces.
- Violet accent colours.
- Modern cards and navigation.
- Subtle borders and shadows.
- Consistent styling across application pages.

## 🛠️ Tech Stack

| Technology | Purpose |
|---|---|
| Java 21 | Core application |
| JavaFX 21 | Desktop UI |
| SQLite | Local database |
| Maven | Build and dependency management |
| CSS | Interface styling |

## 🚀 Getting Started

### Requirements
- Java JDK 21 or newer.
- Maven 3.9 or newer.

### Installation

Clone the repository:

```bash
git clone https://github.com/chirayu-lab/penny.git
cd penny
```

Build the application:

```bash
mvn clean test package
```

Run Penny:

```bash
mvn javafx:run
```

## 💾 Data Storage

Penny uses a local SQLite database.

The database file (`penny.db`) is generated locally when the application initializes. Your financial records are stored locally rather than requiring a remote database.

**Important:** Back up your database file before making major changes or moving the application.

## 🧪 Testing

Run the test suite:

```bash
mvn test
```

The project currently includes service-level tests for core functionality.

## 🗺️ Roadmap

- [ ] Monthly financial reports.
- [ ] CSV export and import.
- [ ] Database backup and restore.
- [ ] Recurring transactions.
- [ ] More detailed spending analytics.
- [ ] Additional dashboard customizations.

## 👨‍💻 Author

**Chirayu Mishra**

GitHub: [@chirayu-lab](https://github.com/chirayu-lab)

---

Built with Java, JavaFX and a little bit of purple. 
