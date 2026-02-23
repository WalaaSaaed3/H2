import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class LibraryBookTracker {
    public static void main(String[] args) {
        try {
            if (args.length < 2) {
                throw new InsufficientArgumentsException("Fewer than two command-line arguments.");
            }

            String fileName = args[0];
            String op = args[1];

            if (!fileName.toLowerCase().endsWith(".txt")) {
                throw new InvalidFileNameException("First argument does not end with .txt.");
            }

            File f = new File(fileName);
            if (!f.exists()) {
                if (f.getParentFile() != null) f.getParentFile().mkdirs();
                f.createNewFile();
            }

            ArrayList<Book> bookList = new ArrayList<>();
            int validRecords = 0;
            int errorCount = countExistingErrors();

            try (BufferedReader reader = new BufferedReader(new FileReader(f))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.trim().isEmpty()) continue;
                    try {
                        String[] parts = line.split(":");
                        if (parts.length != 4) throw new MalformedBookEntryException("Missing fields");
                        
                        int copies = Integer.parseInt(parts[3].trim());
                        Book book = new Book(parts[0].trim(), parts[1].trim(), parts[2].trim(), copies);
                        bookList.add(book);
                        validRecords++;
                    } catch (BookCatalogException e) {
                        log(fileName, line, e);
                        errorCount++;
                    }
                }
            }

            ArrayList<Book> searchResults = new ArrayList<>();
            int addedCount = 0;
            boolean isAddOp = op.contains(":");

            if (isAddOp) {
                try {
                    String[] parts = op.split(":");
                    if (parts.length != 4) throw new MalformedBookEntryException("Invalid add format");
                    
                    int copies = Integer.parseInt(parts[3].trim());
                    Book nb = new Book(parts[0].trim(), parts[1].trim(), parts[2].trim(), copies);
                    
                    for (Book b : bookList) {
                        if (b.getISBN().equals(nb.getISBN())) {
                            throw new DuplicateISBNException("ISBN already exists");
                        }
                    }

                    bookList.add(nb);
                    addedCount = 1;
                    Collections.sort(bookList, (b1, b2) -> b1.getTitle().compareToIgnoreCase(b2.getTitle()));
                    save(f, bookList);
                    searchResults.add(nb); 
                } catch (Exception e) {
                    log(fileName, op, e);
                    errorCount++;
                    System.out.println("Error: Could not add book. See errors.log");
                }
            } else {
                for (Book b : bookList) {
                    if (b.getTitle().toLowerCase().contains(op.toLowerCase()) || b.getISBN().equals(op)) {
                        searchResults.add(b);
                    }
                }
            }

            if (!searchResults.isEmpty()) {
                System.out.printf("\n%-30s %-20s %-15s %5s\n", "Title", "Author", "ISBN", "Copies");
                System.out.println("---------------------------------------------------------------------------");
                for (Book b : searchResults) {
                    System.out.printf("%-30.30s %-20.20s %-15s %5d\n", b.getTitle(), b.getAuthor(), b.getISBN(), b.getCopies());
                }
            }

            System.out.println("\nNumber of valid records processed: " + validRecords);
            System.out.println("Number of search results: " + (isAddOp ? 0 : searchResults.size()));
            System.out.println("Number of books added: " + addedCount);
            System.out.println("Number of errors encountered: " + errorCount);

        } catch (Exception e) {
            System.out.println(e.getClass().getSimpleName() + ": " + e.getMessage());
        } finally {
            System.out.println("Thank you for using the Library Book Tracker.");
        }
    }

    private static int countExistingErrors() {
        int count = 0;
        File f = new File("errors.log");
        if (f.exists()) {
            try (BufferedReader br = new BufferedReader(new FileReader(f))) {
                while (br.readLine() != null) count++;
            } catch (IOException ignored) {}
        }
        return count;
    }

    private static void log(String path, String data, Exception e) {
        try {
            File catalogFile = new File(path);
            File parent = catalogFile.getAbsoluteFile().getParentFile();
            File errorFile = (parent != null) ? new File(parent, "errors.log") : new File("errors.log");
            try (PrintWriter pw = new PrintWriter(new FileWriter(errorFile, true))) {
                String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"));
                pw.println("[" + time + "] INVALID LINE: \"" + data + "\" - " + e.getClass().getSimpleName() + ": " + e.getMessage());
            }
        } catch (IOException ignored) {}
    }

    private static void save(File f, ArrayList<Book> list) throws IOException {
        try (PrintWriter pw = new PrintWriter(new FileWriter(f))) {
            for (Book b : list) pw.println(b.toString());
        }
    }
}