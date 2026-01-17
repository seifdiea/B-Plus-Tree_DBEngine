import java.io.IOException;
import java.util.Hashtable;
import java.util.Random;

public class Test {
    public static void main(String[] args) throws DBAppException, IOException, ClassNotFoundException {
            String strTableName = "Test";
            DBApp	dbApp = new DBApp( );

            Hashtable htblColNameType = new Hashtable( );
            htblColNameType.put("id", "java.lang.Integer");
            htblColNameType.put("name", "java.lang.String");
            htblColNameType.put("gpa", "java.lang.double");
            dbApp.createTable( strTableName, "id", htblColNameType );
            Table table = Table.deserializeTable(strTableName);

            Hashtable htblColNameValue = new Hashtable( );

            String[] names = {"John", "Sarah", "Michael", "Emma", "Robert", "Olivia", "William", "Ava", "James", "Isabella", "Logan",
                    "Sophia", "Benjamin", "Mia", "Mason", "Amelia", "Elijah", "Harper", "Oliver", "Evelyn"
                    , "Seif", "Omar", "Ahmed", "William", "Jack", "Hala", "Mariam", "Nour", "Youssef", "Ali", "Mohamed", "Hassan"};
            double[] gpas = {0.7, 0.8, 0.9, 1.0, 1.1, 1.2, 1.3, 1.4, 1.5, 2.0, 2.5, 3.0, 3.5, 4.0, 4.5, 5.0};
            Random random = new Random();

            for (int i = 0; i < 200; i++) {
                    int id = 1000 + random.nextInt(9000);
                    htblColNameValue.put("id", id);
                    htblColNameValue.put("name", names[random.nextInt(names.length)]);
                    htblColNameValue.put("gpa", gpas[random.nextInt(gpas.length)]);
                    dbApp.insertIntoTable(strTableName, htblColNameValue);
                    htblColNameValue.clear();
            }
            dbApp.createIndex( strTableName, "gpa", "gpaIndex" );
            table = Table.deserializeTable(strTableName);
            printTable(table);
//            BTree tree = BTree.deserializeTree("gpaIndex");
//            tree.print();
            htblColNameValue.clear();
            htblColNameValue.put("name", new String("William"));
            dbApp.deleteFromTable(strTableName, htblColNameValue);
            table = Table.deserializeTable(strTableName);
            printTable(table);
            System.out.println(table.getPageFilePaths().toString());
            System.out.println(table.getPageFilePaths().size());
//            SQLTerm[] arrSQLTerms;
//            arrSQLTerms = new SQLTerm[4];
//
//            arrSQLTerms[0] = new SQLTerm();
//            arrSQLTerms[0]._strTableName =  "Test";
//            arrSQLTerms[0]._strColumnName=  "gpa";
//            arrSQLTerms[0]._strOperator  =  "<=";
//            arrSQLTerms[0]._objValue     =  new Double( 0.8 );
//
//            arrSQLTerms[1] = new SQLTerm();
//            arrSQLTerms[1]._strTableName =  "Test";
//            arrSQLTerms[1]._strColumnName=  "name";
//            arrSQLTerms[1]._strOperator  =  "=";
//            arrSQLTerms[1]._objValue     =  "Sarah";
//
//            arrSQLTerms[2] = new SQLTerm();
//            arrSQLTerms[2]._strTableName =  "Test";
//            arrSQLTerms[2]._strColumnName=  "gpa";
//            arrSQLTerms[2]._strOperator  =  ">=";
//            arrSQLTerms[2]._objValue     =  new Double( 1.1 );
//
//            arrSQLTerms[3] = new SQLTerm();
//            arrSQLTerms[3]._strTableName =  "Test";
//            arrSQLTerms[3]._strColumnName=  "name";
//            arrSQLTerms[3]._strOperator  =  "=";
//            arrSQLTerms[3]._objValue     =  "William";
//
//            String[]strarrOperators = new String[3];
//            strarrOperators[0] = "AND";
//            strarrOperators[1] = "OR";
//            strarrOperators[2] = "AND";
//            // select * from Test where gpa < 1.1 AND name = 'Sarah' OR gpa > 0.9 AND name = 'William'
//            Iterator resultSet = dbApp.selectFromTable(arrSQLTerms , strarrOperators);
//            if (!resultSet.hasNext()) {
//                    System.out.println("No Results");
//            } else {
//                    while(resultSet.hasNext()){
//                            System.out.println(resultSet.next());
//                    }
//            }
    }

    //e3mel method te print el table
    public static void printTable(Table table) throws IOException, ClassNotFoundException {
        for (int i = 0; i < table.getPageFilePaths().size(); i++) {
            System.out.println(Page.deserializePage(table.getPageFilePaths().get(i)).toString());
        }
    }



}
