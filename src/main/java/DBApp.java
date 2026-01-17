
/** * @author Wael Abouelsaadat */

import java.io.*;
import java.lang.reflect.Array;
import java.util.*;
public class DBApp {

	BTree treeList = new BTree<>();
	public DBApp() {

	}

	// this does whatever initialization you would like 
	// or leave it empty if there is no code you want to 
	// execute at application startup 
	public void init() throws IOException, ClassNotFoundException {
		File directory = new File(".");
		File[] files = directory.listFiles();

		if (files != null) {
			for (File file : files) {
				if (file.isFile() && file.getName().contains("Index")) {
					BTree.deserializeTree(file.getName());
					treeList.insert(file.getName(), file);
				}
			}
		}

	}


	// following method creates one table only
	// strClusteringKeyColumn is the name of the column that will be the primary
	// key and the clustering column as well. The data type of that column will
	// be passed in htblColNameType
	// htblColNameValue will have the column name as key and the data 
	// type as value
	public void createTable(String strTableName,
							String strClusteringKeyColumn,
							Hashtable<String, String> htblColNameType) throws DBAppException {
		ArrayList<ColumnMetadata> m = new ArrayList<>();
		htblColNameType.forEach((key, value) -> {
			ColumnMetadata metadata = new ColumnMetadata(key,value, strClusteringKeyColumn.equals(key), "null");
			m.add(metadata);
		});
		Table table = new Table(strTableName, m);
		table.setClusteringKey(strClusteringKeyColumn);
		try {
			table.saveMetadataToFile("metadata.csv");
			table.serializeTable(strTableName);
		} catch (IOException e) {
			System.out.println(e.getMessage());
		}
	}

	public void createIndexHelper(String strTableName, String strColName, String strIndexName,BTree tree)throws DBAppException{
		try {
			Table table = Table.deserializeTable(strTableName);
			ArrayList<String> pageFilePaths = table.getPageFilePaths();
			for (int j = 0; j < pageFilePaths.size(); j++) {
				Page page = Page.deserializePage(pageFilePaths.get(j));
				Vector<Tuple> tuples = page.getTuples();
				for (int k = 0; k < tuples.size(); k++) {
					Comparable value = (Comparable) tuples.get(k).getTuple().get(strColName);
					tree.insert(value, page.getPageIndex());
				}
			}
			tree.serializeTree(strIndexName);
		}catch (FileNotFoundException e) {
			e.getMessage();
		} catch (IOException e) {
			e.getMessage();
		} catch (ClassNotFoundException e) {
			e.getMessage();
		}
	}
	// following method creates a B+tree index 
public void createIndex(String strTableName, String strColName, String strIndexName) throws DBAppException {
    try {
		File file = new File(strIndexName);
		if (!file.exists()) {
			BufferedReader reader = new BufferedReader(new FileReader("metadata.csv"));
			String line;
			List<String> lines = new ArrayList<>();
			while ((line = reader.readLine()) != null) {
				lines.add(line);
			}
			reader.close();
			for (int i = 0; i < lines.size(); i++) {
				String[] parts = lines.get(i).split(",");
				if (parts[0].equals(strTableName) && parts[1].equals(strColName)) {
					if(parts[2].equals("java.lang.Integer")){
						IntArrayBTree tree = new IntArrayBTree();
						createIndexHelper(strTableName,strColName,strIndexName,tree);
					}
					if(parts[2].equals("java.lang.String")){
						StringArrayBTree tree = new StringArrayBTree();
						createIndexHelper(strTableName,strColName,strIndexName,tree);
					}
					if(parts[2].equals("java.lang.double")) {
						DoubleArrayBTree tree = new DoubleArrayBTree();
						createIndexHelper(strTableName,strColName,strIndexName,tree);
					}
					parts[4] = strIndexName;
					parts[5] = "B+tree";
					lines.set(i, String.join(",", parts));
					break;
				}
			}
			BufferedWriter writer = new BufferedWriter(new FileWriter("metadata.csv"));
			for (String updatedLine : lines) {
				writer.write(updatedLine);
				writer.newLine();
			}
			writer.close();
		}
    } catch (FileNotFoundException e) {
        e.getMessage();
    } catch (IOException e) {
        e.getMessage();
    }
}


	// following method inserts one row only. 
	// htblColNameValue must include a value for the primary key
	// 1- Check Column names and data types from metadata.csv
	// 2- Clustering key has a value
	// 3- if column has an index we must add the new value to it's corresponding B+Tree
	public void insertIntoTable(String strTableName,
								Hashtable<String,Object>  htblColNameValue) throws DBAppException, NullPointerException{
		try {
			File file = new File("metadata.csv");
			for (Map.Entry<String, Object> entry : htblColNameValue.entrySet()) {
				String colName = entry.getKey();
				Object value = entry.getValue();
				BufferedReader reader = new BufferedReader(new FileReader(file));
				String line;
				while ((line = reader.readLine()) != null) {
					String[] parts = line.split(",");
					if (parts[0].equals(strTableName) && parts[1].equals(colName)) {
						if (parts[3].equals("true") && (value == null || value.equals("null"))) {
							throw new DBAppException("null value given for Primary key");
						}
						if (!((value instanceof Integer && parts[2].equals("java.lang.Integer")) || (value instanceof Double && parts[2].equals("java.lang.double"))
								|| (value instanceof String && parts[2].equals("java.lang.String")))) {
							throw new DBAppException("Wrong Data type for " + colName);
						}
						reader.close();
						break;
					}
				}
				String key = Table.deserializeTable(strTableName).getClusteringKey();
				try {
					if (htblColNameValue.get(key).equals(null)) {

					}
				} catch (NullPointerException x){
					throw  new DBAppException("Primary key doesn't exist in the inserted values");
				}
			}

			Tuple tuple = new Tuple(); // I edited this part to make it actually work
			String line;
			BufferedReader reader = new BufferedReader(new FileReader(file));
			ArrayList<String> strIndexName = new ArrayList<>();
			ArrayList<String> strColName = new ArrayList<>();
			while ((line = reader.readLine()) != null) {
				String[] parts = line.split(",");
				if (parts[0].equals(strTableName)) {
					if (htblColNameValue.get(parts[1]) != null)
						tuple.getTuple().put(parts[1], htblColNameValue.get(parts[1]));
					else
						tuple.getTuple().put(parts[1], "null");
					if(parts[5].equals("B+tree")){
						strIndexName.add(parts[4]);
						strColName.add(parts[1]);
					}
				}
			}

			IntArrayBTree intTree;
			StringArrayBTree strTree;
			DoubleArrayBTree doubleTree;
			Table table = Table.deserializeTable(strTableName);
			String key = table.getClusteringKey();
			ArrayList<String> pages = table.getPageFilePaths(); // [Student1, Student2] etc...
			if(pages.isEmpty()){ // No pages fa ben create we ben insert 3alatool
				table.createPage();
				Page page = Page.deserializePage(pages.get(0));
				page.getTuples().add(0,tuple);
				for(int i=0;i<strIndexName.size();i++){
					BTree t = BTree.deserializeTree(strIndexName.get(i));
					if(t instanceof IntArrayBTree) {
						intTree = (IntArrayBTree) t;
						intTree.insert((Integer) tuple.getTuple().get(strColName.get(i)), page.getPageIndex());
					} else if(t instanceof StringArrayBTree) {
						strTree = (StringArrayBTree) t;
						strTree.insert((String) tuple.getTuple().get(strColName.get(i)),page.getPageIndex());
					} else if(t instanceof DoubleArrayBTree) {
						doubleTree = (DoubleArrayBTree) t;
						doubleTree.insert((Double) tuple.getTuple().get(strColName.get(i)), page.getPageIndex());
					}
				}
				page.serializePage();
				return;
			}
				int pageIndex = table.tuplePageIndex(tuple); // bengeeb index el page ely handa5al feeha el tuple
				Page page = Page.deserializePage(pages.get(pageIndex)); //gebna el page ely han insert feeha
				if (page.getTuples().size()<page.getSize()) {//Neshoof law feeh makan (Also el mfrood ne check be N ely fel page class fa lesa has2al 3anha)
					page.insertTuple(tuple, key);
					for(int i=0;i<strIndexName.size();i++){
						BTree t = BTree.deserializeTree(strIndexName.get(i));
						if(t instanceof IntArrayBTree) {
							intTree = (IntArrayBTree) t;
							intTree.insert((Integer) tuple.getTuple().get(strColName.get(i)), page.getPageIndex());
						} else if(t instanceof StringArrayBTree) {
							strTree = (StringArrayBTree) t;
							strTree.insert((String) tuple.getTuple().get(strColName.get(i)),page.getPageIndex());
						} else if(t instanceof DoubleArrayBTree) {
							doubleTree = (DoubleArrayBTree) t;
							doubleTree.insert((Double) tuple.getTuple().get(strColName.get(i)), page.getPageIndex());
						}
					}
				} else {
					Vector<Tuple> tuples = page.getTuples();
					Tuple lastTuple = tuples.get(tuples.size() - 1);
					boolean inserted = false;
					if(compare(tuple,lastTuple,key)<0) { // law el key ely ben da5alo a2al men el max, insert hena we ba3daha shoof el lastTuples ne7otohom feen odam
						for(int i=0;i<strIndexName.size();i++){
							BTree t = BTree.deserializeTree(strIndexName.get(i));
							if(t instanceof IntArrayBTree) {
								intTree = (IntArrayBTree) t;
								intTree.remove((Integer) lastTuple.getTuple().get(strColName.get(i)), page.getPageIndex());
							} else if(t instanceof StringArrayBTree) {
								strTree = (StringArrayBTree) t;
								strTree.remove((String) lastTuple.getTuple().get(strColName.get(i)),page.getPageIndex());
							} else if(t instanceof DoubleArrayBTree) {
								doubleTree = (DoubleArrayBTree) t;
								doubleTree.remove((Double) lastTuple.getTuple().get(strColName.get(i)), page.getPageIndex());
							}
						}
						page.deleteLastTuple();
						page.insertTuple(tuple, key);
						for(int i=0;i<strIndexName.size();i++){
							BTree t = BTree.deserializeTree(strIndexName.get(i));
							if(t instanceof IntArrayBTree) {
								intTree = (IntArrayBTree) t;
								intTree.insert((Integer) tuple.getTuple().get(strColName.get(i)), page.getPageIndex());
							} else if(t instanceof StringArrayBTree) {
								strTree = (StringArrayBTree) t;
								strTree.insert((String) tuple.getTuple().get(strColName.get(i)),page.getPageIndex());
							} else if(t instanceof DoubleArrayBTree) {
								doubleTree = (DoubleArrayBTree) t;
								doubleTree.insert((Double) tuple.getTuple().get(strColName.get(i)), page.getPageIndex());
							}
						}
						if (page.getPageName().equals(pages.get(pages.size()-1))) { // it's the last page fa hane3mel page gedeeda to insert the last tuple in
							table.createPage();
							Page newPage = Page.deserializePage(pages.get(pages.size() - 1));
							newPage.getTuples().add(0, lastTuple);
							for(int i=0;i<strIndexName.size();i++){
								BTree t = BTree.deserializeTree(strIndexName.get(i));
								if(t instanceof IntArrayBTree) {
									intTree = (IntArrayBTree) t;
									intTree.insert((Integer) lastTuple.getTuple().get(strColName.get(i)), newPage.getPageIndex());
								} else if(t instanceof StringArrayBTree) {
									strTree = (StringArrayBTree) t;
									strTree.insert((String) lastTuple.getTuple().get(strColName.get(i)),newPage.getPageIndex());
								} else if(t instanceof DoubleArrayBTree) {
									doubleTree = (DoubleArrayBTree) t;
									doubleTree.insert((Double) lastTuple.getTuple().get(strColName.get(i)), newPage.getPageIndex());
								}
							}
							newPage.serializePage();
						} else { // hanefdal na5od a5er element ne7oto fel page ely ba3do till it's inserted and if it's not then we create a new page fel a5er 5ales then we insert fel gedeeda
							for (int i = 1; i < pages.size() - pageIndex; i++) {
								Page nextPage = Page.deserializePage(pages.get(pageIndex + i));
								nextPage.getTuples().add(0, lastTuple);
								for(int j=0;j<strIndexName.size();j++){
									BTree t = BTree.deserializeTree(strIndexName.get(j));
									if(t instanceof IntArrayBTree) {
										intTree = (IntArrayBTree) t;
										intTree.insert((Integer) lastTuple.getTuple().get(strColName.get(j)), nextPage.getPageIndex());
									} else if(t instanceof StringArrayBTree) {
										strTree = (StringArrayBTree) t;
										strTree.insert((String) lastTuple.getTuple().get(strColName.get(j)),nextPage.getPageIndex());
									} else if(t instanceof DoubleArrayBTree) {
										doubleTree = (DoubleArrayBTree) t;
										doubleTree.insert((Double) lastTuple.getTuple().get(strColName.get(j)), nextPage.getPageIndex());
									}
								}
								nextPage.serializePage();
								if (nextPage.getTuples().size() > nextPage.getSize()) {
									tuples = nextPage.getTuples();
									lastTuple = tuples.get(tuples.size() - 1);
									for(int z=0;z<strIndexName.size();z++){
										BTree t = BTree.deserializeTree(strIndexName.get(z));
										if(t instanceof IntArrayBTree) {
											intTree = (IntArrayBTree) t;
											intTree.remove((Integer) lastTuple.getTuple().get(strColName.get(z)), nextPage.getPageIndex());
										} else if(t instanceof StringArrayBTree) {
											strTree = (StringArrayBTree) t;
											strTree.remove((String) lastTuple.getTuple().get(strColName.get(z)), nextPage.getPageIndex());
										} else if(t instanceof DoubleArrayBTree) {
											doubleTree = (DoubleArrayBTree) t;
											doubleTree.remove((Double) lastTuple.getTuple().get(strColName.get(z)), nextPage.getPageIndex());
										}
									}
									nextPage.deleteLastTuple();
								} else {
									inserted = true;
									break;
								}
							}
							if (inserted == false) { // we create a new page fel a5er 5ales then we insert fel gedeeda if not inserted yet
								table.createPage();
								Page lastPage = Page.deserializePage(pages.get(pages.size() - 1));
								lastPage.getTuples().add(0, lastTuple);
								for(int j=0;j<strIndexName.size();j++){
									BTree t = BTree.deserializeTree(strIndexName.get(j));
									if(t instanceof IntArrayBTree) {
										intTree = (IntArrayBTree) t;
										intTree.insert((Integer) lastTuple.getTuple().get(strColName.get(j)), lastPage.getPageIndex());
									} else if(t instanceof StringArrayBTree) {
										strTree = (StringArrayBTree) t;
										strTree.insert((String) lastTuple.getTuple().get(strColName.get(j)),lastPage.getPageIndex());
									} else if(t instanceof DoubleArrayBTree) {
										doubleTree = (DoubleArrayBTree) t;
										doubleTree.insert((Double) lastTuple.getTuple().get(strColName.get(j)), lastPage.getPageIndex());
									}
								}
								lastPage.serializePage();
							}
						}
					} else {
						if (page.getPageName().equals(pages.get(pages.size() - 1))) { // it's the last page fa hane3mel page gedeeda to insert the last tuple in
							table.createPage();
							Page newPage = Page.deserializePage(pages.get(pages.size() - 1));
							newPage.getTuples().add(0, tuple);
							for(int j=0;j<strIndexName.size();j++){
								BTree t = BTree.deserializeTree(strIndexName.get(j));
								if(t instanceof IntArrayBTree) {
									intTree = (IntArrayBTree) t;
									intTree.insert((Integer) tuple.getTuple().get(strColName.get(j)), newPage.getPageIndex());
								} else if(t instanceof StringArrayBTree) {
									strTree = (StringArrayBTree) t;
									strTree.insert((String) tuple.getTuple().get(strColName.get(j)),newPage.getPageIndex());
								} else if(t instanceof DoubleArrayBTree) {
									doubleTree = (DoubleArrayBTree) t;
									doubleTree.insert((Double) tuple.getTuple().get(strColName.get(j)), newPage.getPageIndex());
								}
							}
							newPage.serializePage();
						} else{
							for (int i = 1; i < pages.size() - pageIndex; i++) { // same thing as above bas el awel ben7ot el current tuple since it's value
								Page nextPage = Page.deserializePage(pages.get(pageIndex + i));
								if (i == 1){
									nextPage.getTuples().add(0, tuple);
								for (int j = 0; j < strIndexName.size(); j++) {
									BTree t = BTree.deserializeTree(strIndexName.get(j));
									if (t instanceof IntArrayBTree) {
										intTree = (IntArrayBTree) t;
										intTree.insert((Integer) tuple.getTuple().get(strColName.get(j)), nextPage.getPageIndex());
									} else if (t instanceof StringArrayBTree) {
										strTree = (StringArrayBTree) t;
										strTree.insert((String) tuple.getTuple().get(strColName.get(j)), nextPage.getPageIndex());
									} else if (t instanceof DoubleArrayBTree) {
										doubleTree = (DoubleArrayBTree) t;
										doubleTree.insert((Double) tuple.getTuple().get(strColName.get(j)), nextPage.getPageIndex());
									}
								}
								}
								else {
									nextPage.getTuples().add(0, lastTuple);
									for (int j = 0; j < strIndexName.size(); j++) {
										BTree t = BTree.deserializeTree(strIndexName.get(j));
										if (t instanceof IntArrayBTree) {
											intTree = (IntArrayBTree) t;
											intTree.insert((Integer) lastTuple.getTuple().get(strColName.get(j)), nextPage.getPageIndex());
										} else if (t instanceof StringArrayBTree) {
											strTree = (StringArrayBTree) t;
											strTree.insert((String) lastTuple.getTuple().get(strColName.get(j)), nextPage.getPageIndex());
										} else if (t instanceof DoubleArrayBTree) {
											doubleTree = (DoubleArrayBTree) t;
											doubleTree.insert((Double) lastTuple.getTuple().get(strColName.get(j)), nextPage.getPageIndex());
										}
									}
								}
								nextPage.serializePage();
								if (nextPage.getTuples().size() > nextPage.getSize()) {
									tuples = nextPage.getTuples();
									lastTuple = tuples.get(tuples.size() - 1);
									for (int j = 0; j < strIndexName.size(); j++) {
										BTree t = BTree.deserializeTree(strIndexName.get(j));
										if (t instanceof IntArrayBTree) {
											intTree = (IntArrayBTree) t;
											intTree.remove((Integer) lastTuple.getTuple().get(strColName.get(j)), nextPage.getPageIndex());
										} else if (t instanceof StringArrayBTree) {
											strTree = (StringArrayBTree) t;
											strTree.remove((String) lastTuple.getTuple().get(strColName.get(j)), nextPage.getPageIndex());
										} else if (t instanceof DoubleArrayBTree) {
											doubleTree = (DoubleArrayBTree) t;
											doubleTree.remove((Double) lastTuple.getTuple().get(strColName.get(j)), nextPage.getPageIndex());
										}
									}
									nextPage.deleteLastTuple();
								} else {
									inserted = true;
									break;
								}
							}
						if (!inserted) {
							table.createPage();
							Page lastPage = Page.deserializePage(pages.get(pages.size() - 1));
							lastPage.getTuples().add(0, lastTuple);
							for(int j=0;j<strIndexName.size();j++){
								BTree t = BTree.deserializeTree(strIndexName.get(j));
								if(t instanceof IntArrayBTree) {
									intTree = (IntArrayBTree) t;
									intTree.insert((Integer) lastTuple.getTuple().get(strColName.get(j)), lastPage.getPageIndex());
								} else if(t instanceof StringArrayBTree) {
									strTree = (StringArrayBTree) t;
									strTree.insert((String) lastTuple.getTuple().get(strColName.get(j)),lastPage.getPageIndex());
								} else if(t instanceof DoubleArrayBTree) {
									doubleTree = (DoubleArrayBTree) t;
									doubleTree.insert((Double) lastTuple.getTuple().get(strColName.get(j)), lastPage.getPageIndex());
								}
							}
							lastPage.serializePage();
						}
					}
					}
					}
				table.serializeTable(strTableName);
		} catch (FileNotFoundException e) {
            throw new RuntimeException(e);
        } catch (IOException e) {
            throw new RuntimeException(e);
        } catch (ClassNotFoundException e) {
            throw new RuntimeException(e);
        }

    }

	public int compare(Tuple t1, Tuple t2, Object clusteringKey) {
		Object value1 = t1.getTuple().get(clusteringKey);
		Object value2 = t2.getTuple().get(clusteringKey);

		if (value1 instanceof Comparable && value2 instanceof Comparable) {
			@SuppressWarnings("unchecked")
			Comparable<Object> comparableValue1 = (Comparable<Object>) value1;
			return comparableValue1.compareTo(value2);
		} else {
			return 0;
		}
	}

	// following method updates one row only
	// htblColNameValue holds the key and new value 
	// htblColNameValue will not include clustering key as column name
	// strClusteringKeyValue is the value to look for to find the row to update.
	public void updateTable(String strTableName, String strClusteringKeyValue,
							Hashtable<String, Object> htblColNameValue) throws DBAppException {
		try {
			Table table = Table.deserializeTable(strTableName);
			String key = table.getClusteringKey();
			ArrayList<String> pages = table.getPageFilePaths();

			BufferedReader reader = new BufferedReader(new FileReader("metadata.csv"));
			String line;
			Hashtable<String, String> metadata = new Hashtable<>();
			while ((line = reader.readLine()) != null) {
				String[] parts = line.split(",");
				if (parts[0].equals(strTableName)) {
					metadata.put(parts[1], parts[2].toLowerCase());
				}
			}
			reader.close();

			Hashtable<String, Object> tupleKey = new Hashtable<>();
			int pageIndex;
			tupleKey.put(key, strClusteringKeyValue);
			Tuple keyTuple = new Tuple(tupleKey);
			ArrayList<Object> minArray = new ArrayList<>();
			if (table.getPageFilePaths().size()==1){
				pageIndex = 0;
			} else
				for (int i = 0; i < table.getPageFilePaths().size(); i++) {
					String pageName = table.getPageFilePaths().get(i);
					Page page = Page.deserializePage(pageName);
					Object min = page.getTuples().get(0).getTuple().get(key);
					minArray.add(min);
				}
			int left = 0;
			int right = minArray.size() - 1;
			while (left <= right) {
				int mid = left + (right - left) / 2;
				if (minArray.get(mid) instanceof Integer){
					if (((Integer) minArray.get(mid)).compareTo((Integer) Integer.parseInt(strClusteringKeyValue)) == 0) {
						pageIndex = mid;
					} else if (((Integer) minArray.get(mid)).compareTo((Integer) Integer.parseInt(strClusteringKeyValue)) < 0) {
						left = mid + 1;
					} else {
						right = mid - 1;
					}
				} else if (minArray.get(mid) instanceof Double) {
					if (((Double) minArray.get(mid)).compareTo((Double) Double.parseDouble(strClusteringKeyValue)) == 0) {
						pageIndex = mid;
					} else if (((Double) minArray.get(mid)).compareTo((Double) Double.parseDouble(strClusteringKeyValue)) < 0) {
						left = mid + 1;
					} else {
						right = mid - 1;
					}
				} else if ( minArray.get(mid) instanceof String){
					if (((String) minArray.get(mid)).compareTo((String) strClusteringKeyValue) == 0) {
						pageIndex = mid;
					} else if (((String) minArray.get(mid)).compareTo((String) strClusteringKeyValue) < 0) {
						left = mid + 1;
					} else {
						right = mid - 1;
					}
				}
			}
			// If the target is not found, left is the insertion point
			pageIndex = left-1;
			Page page = Page.deserializePage(pages.get(pageIndex));
			Vector<Tuple> tuples = page.getTuples();
			for (Tuple tuple : tuples) {
				if ((tuple.getTuple().get(key).toString()).equals(strClusteringKeyValue)) {
					for (Map.Entry<String, Object> entry : htblColNameValue.entrySet()) {
						String colName = entry.getKey();
						Object value = entry.getValue();
						if (colName.equals(key)) {
							throw new DBAppException("Cannot update the clustering key.");
						}
						if (!metadata.containsKey(colName)) {
							throw new DBAppException("Column " + colName + " does not exist in the table.");
						}
						String expectedType = metadata.get(colName);
						if (!value.getClass().getName().toLowerCase().equals(expectedType)) {
							throw new DBAppException("Data type mismatch for column " + colName + ". Expected " + expectedType + " but got " + value.getClass().getName().toLowerCase());
						}
						tuple.getTuple().put(colName, value);
					}
					page.serializePage();
					return;
				}
			}

			throw new DBAppException("No tuple with clustering key value " + strClusteringKeyValue + " found in the table.");
		} catch (FileNotFoundException e) {
			throw new DBAppException("File not found: " + e.getMessage());
		} catch (IOException e) {
			throw new DBAppException("IO Exception: " + e.getMessage());
		} catch (ClassNotFoundException e) {
			throw new DBAppException("Class not found: " + e.getMessage());
		}
	}

	private static int compare(Object obj1, Object obj2) {
		if (obj1 instanceof String && obj2 instanceof String) {
			return ((String) obj1).compareTo((String) obj2);
		} else if (obj1 instanceof Double && obj2 instanceof Double) {
			return Double.compare((Double) obj1, (Double) obj2);
		} else if (obj1 instanceof Integer && obj2 instanceof Integer) {
			return Integer.compare((Integer) obj1, (Integer) obj2);
		} else {
			// If types are not compatible, return 0 (assuming they are equal)
			return 0;
		}
	}


	// following method could be used to delete one or more rows.
	// htblColNameValue holds the key and value. This will be used in search 
	// to identify which rows/tuples to delete. 	
	// htblColNameValue enteries are ANDED together
	// if page is empty delete it
	// delete every tuple with the given values for the columns
	// if tuple has an index use that index to delete the tuple
public void deleteFromTable(String strTableName, Hashtable<String, Object> htblColNameValue) throws DBAppException {
    try {
        Table table = Table.deserializeTable(strTableName);
        ArrayList<String> pageFilePaths = table.getPageFilePaths();
        ArrayList<String> pagesToRemove = new ArrayList<>(); //el pages ely hanms7ha law empty
		File file = new File("metadata.csv");
		BufferedReader reader = new BufferedReader(new FileReader(file));
		String line;
		ArrayList<String> strIndexName = new ArrayList<>();
		ArrayList<String> strColName = new ArrayList<>();
		IntArrayBTree intTree;
		StringArrayBTree strTree;
		DoubleArrayBTree doubleTree;
		ArrayList<BTree> bList = new ArrayList<>();
		while ((line = reader.readLine()) != null) {
			String[] parts = line.split(",");
			if (parts[0].equals(strTableName)) {
				if(parts[5].equals("B+tree")){
					strIndexName.add(parts[4]);
					BTree t = BTree.deserializeTree(parts[4]);
					bList.add(t);
					strColName.add(parts[1]);
				}
			}
		}

        for (String pageFilePath : pageFilePaths) {
            Page page = Page.deserializePage(pageFilePath);
            Vector<Tuple> tuples = page.getTuples();
            Vector<Tuple> tuplesToRemove = new Vector<>(); //el tuples ely hanms7ha

            for (Tuple tuple : tuples) {
                Hashtable<String, Object> tupleData = tuple.getTuple();
                boolean shouldDelete = true;

                for (Map.Entry<String, Object> entry : htblColNameValue.entrySet()) {
                    if (!tupleData.get(entry.getKey()).equals(entry.getValue())) { //law el tuple msh match 3ala el values ely 3ayzyn nms7hom
                        shouldDelete = false; // msh hanms7 el tuple
                        break;
                    }
                }

                if (shouldDelete) { // law el tuple match 3ala el values ely 3ayzyn nms7hom then we delete it
                    tuplesToRemove.add(tuple);
                }
            }

			for(Tuple tuple: tuplesToRemove) {
					for (String key : htblColNameValue.keySet()) {
						int index = strColName.indexOf(key);
						if(index == -1){
							continue;
						}
						else {
							BTree tree = bList.get(index);
							if (tree instanceof IntArrayBTree) {
								intTree = (IntArrayBTree) tree;
								intTree.remove((Integer) tuple.getTuple().get(key), page.getPageIndex());
							} else if (tree instanceof StringArrayBTree) {
								strTree = (StringArrayBTree) tree;
								strTree.remove((String) tuple.getTuple().get(key), page.getPageIndex());
							} else {
								doubleTree = (DoubleArrayBTree) tree;
								doubleTree.remove((Double) tuple.getTuple().get(key), page.getPageIndex());
							}
						}
					}

			}
            tuples.removeAll(tuplesToRemove);

            if (tuples.isEmpty()) {
                pagesToRemove.add(page.getPageName());// law el page empty hanms7ha
            }
			page.serializePage();
        }
        pageFilePaths.removeAll(pagesToRemove); // hanms7 el pages ely empty
        table.serializeTable(strTableName);
    } catch (IOException | ClassNotFoundException e) {
        throw new DBAppException("Error in deleteFromTable: " + e.getMessage());
    }
}
	// SQLTerm is a class that holds the following information
	// _strTableName: the table name
	// _strColumnName: the column name
	// _strOperator: the comparison operator
	// _objValue: the value to compare with
	// Operator Inside SQLTerm can either be >, >=, <, <=, != or =
	// strarrOperators is an array of strings that holds the following information
	// AND, OR, or XOR.
	// precedence is as follows: AND then OR then XOR
public Iterator selectFromTable(SQLTerm[] arrSQLTerms, String[] strarrOperators) throws DBAppException {
    if (arrSQLTerms.length != strarrOperators.length + 1) {
        System.out.println("Not enough SQLTerms or operators.");
        return Collections.emptyIterator();
    }
    try {
        Table table = Table.deserializeTable(arrSQLTerms[0]._strTableName);
        ArrayList<String> pageFilePaths = table.getPageFilePaths();
        ArrayList<Tuple> result = new ArrayList<>();
        for (String pageFilePath : pageFilePaths) {
            Page page = Page.deserializePage(pageFilePath);
            Vector<Tuple> tuples = page.getTuples();
            for (Tuple tuple : tuples) {
                ArrayList<Boolean> conditionsSatisfied = new ArrayList<>();
                for (int i = 0; i < arrSQLTerms.length; i++) {
                    SQLTerm sqlTerm = arrSQLTerms[i];
                    String columnName = sqlTerm._strColumnName;
                    Object value = sqlTerm._objValue;
                    String operator = sqlTerm._strOperator;
                    Object tupleValue = tuple.getTuple().get(columnName);
                    if (operator.equals("=")) {
                        conditionsSatisfied.add(tupleValue.equals(value));
                    } else if (operator.equals("!=")) {
                        conditionsSatisfied.add(!tupleValue.equals(value));
                    } else if (operator.equals(">")) {
                        conditionsSatisfied.add(((Comparable) tupleValue).compareTo(value) > 0);
                    } else if (operator.equals(">=")) {
                        conditionsSatisfied.add(((Comparable) tupleValue).compareTo(value) >= 0);
                    } else if (operator.equals("<")) {
                        conditionsSatisfied.add(((Comparable) tupleValue).compareTo(value) < 0 );
                    } else if (operator.equals("<=")) {
                        conditionsSatisfied.add(((Comparable) tupleValue).compareTo(value) <= 0);
                    }
                }
				ArrayList<String> operators = new ArrayList<>();
				for (int i = 0; i < strarrOperators.length; i++) {
					operators.add(strarrOperators[i]);
				}
				boolean shouldAdd = conditionsSatisfied.get(0); // i = 1
                for (int i = 0; i < operators.size(); i++) {   // [True, False, False]
					if (operators.get(i).equals("AND")) {      // [AND, OR, AND]
						shouldAdd = conditionsSatisfied.get(i) && conditionsSatisfied.get(i + 1);
						conditionsSatisfied.remove(i + 1);
						conditionsSatisfied.set(i, shouldAdd);
						operators.remove(i);
						i--;
					}
                }
				for (int i = 0; i < operators.size(); i++) {
					if (operators.get(i).equals("OR")) {
						shouldAdd = conditionsSatisfied.get(i) || conditionsSatisfied.get(i + 1);
						conditionsSatisfied.remove(i + 1);
						conditionsSatisfied.set(i, shouldAdd);
						operators.remove(i);
						i--;
					}
				}
				for(int i = 0; i < operators.size(); i++) {
					if (operators.get(i).equals("XOR")) {
						shouldAdd = conditionsSatisfied.get(i) ^ conditionsSatisfied.get(i + 1);
						conditionsSatisfied.remove(i + 1);
						conditionsSatisfied.set(i, shouldAdd);
						operators.remove(i);
						i--;
					}
				}
                if (shouldAdd) {
                    result.add(tuple);
                }
            }
        }
        return result.iterator();
    } catch (IOException | ClassNotFoundException e) {
        throw new DBAppException("Error in selectFromTable: " + e.getMessage());
    }
}
	public static void main( String[] args ){
	
	try{
			String strTableName = "Student";
			DBApp	dbApp = new DBApp( );
			
			Hashtable htblColNameType = new Hashtable( );
			htblColNameType.put("id", "java.lang.Integer");
			htblColNameType.put("name", "java.lang.String");
			htblColNameType.put("gpa", "java.lang.double");
			dbApp.createTable( strTableName, "id", htblColNameType );
			dbApp.createIndex( strTableName, "gpa", "gpaIndex" );

			Hashtable htblColNameValue = new Hashtable( );
			htblColNameValue.put("id", new Integer( 2343432 ));
			htblColNameValue.put("name", new String("Ahmed Noor" ) );
			htblColNameValue.put("gpa", new Double( 0.95 ) );
			dbApp.insertIntoTable( strTableName , htblColNameValue );

			htblColNameValue.clear( );
			htblColNameValue.put("id", new Integer( 453455 ));
			htblColNameValue.put("name", new String("Ahmed Noor" ) );
			htblColNameValue.put("gpa", new Double( 0.95 ) );
			dbApp.insertIntoTable( strTableName , htblColNameValue );

			htblColNameValue.clear( );
			htblColNameValue.put("id", new Integer( 5674567 ));
			htblColNameValue.put("name", new String("Dalia Noor" ) );
			htblColNameValue.put("gpa", new Double( 1.25 ) );
			dbApp.insertIntoTable( strTableName , htblColNameValue );

			htblColNameValue.clear( );
			htblColNameValue.put("id", new Integer( 23498 ));
			htblColNameValue.put("name", new String("John Noor" ) );
			htblColNameValue.put("gpa", new Double( 1.5 ) );
			dbApp.insertIntoTable( strTableName , htblColNameValue );

			htblColNameValue.clear( );
			htblColNameValue.put("id", new Integer( 78452 ));
			htblColNameValue.put("name", new String("Zaky Noor" ) );
			htblColNameValue.put("gpa", new Double( 0.88 ) );
			dbApp.insertIntoTable( strTableName , htblColNameValue );

			String tuplePrint = Page.deserializePage(Table.deserializeTable(strTableName).getPageFilePaths().get(0)).getTuples().get(0).getTuple().toString();
			System.out.print(tuplePrint);



			SQLTerm[] arrSQLTerms;
			arrSQLTerms = new SQLTerm[2];
			arrSQLTerms[0] = new SQLTerm();
			arrSQLTerms[0]._strTableName =  "Student";
			arrSQLTerms[0]._strColumnName=  "name";
			arrSQLTerms[0]._strOperator  =  "=";
			arrSQLTerms[0]._objValue     =  "John Noor";

			arrSQLTerms[1] = new SQLTerm();
			arrSQLTerms[1]._strTableName =  "Student";
			arrSQLTerms[1]._strColumnName=  "gpa";
			arrSQLTerms[1]._strOperator  =  "=";
			arrSQLTerms[1]._objValue     =  new Double( 1.5 );

			String[]strarrOperators = new String[1];
			strarrOperators[0] = "OR";
			// select * from Student where name = "John Noor" or gpa = 1.5;
			Iterator resultSet = dbApp.selectFromTable(arrSQLTerms , strarrOperators);
			while(resultSet.hasNext()){
				System.out.println(resultSet.next());
			}
		}
		catch(Exception exp){
			exp.printStackTrace( );
		}
	}

}

class IntArrayBTree extends BTree<Integer, ArrayList<Integer>> {

	//key and pageIndex
	public void insert(int key, int value) {
		ArrayList<Integer> l = super.search(key);
		if(l == null){
			l = new ArrayList<>();
			l.add(value); //no duplicates
			super.insert(key, l);
		}
		else{
			l.add(value); //no duplicates
		}

	}

	public void update(int key, int newKey, int pageIndex) {
		ArrayList<Integer> l = super.search(key);
		if (l == null) {
			return;
		}
		this.remove(key, pageIndex);
		this.insert(newKey,pageIndex);
//		ArrayList<Integer> n = super.search(newKey);
//		if (n == null) {
//			n = new ArrayList<>();
//			n.add(pageIndex);
//			super.insert(newKey	, n);
//		} else {
//			n.add(pageIndex);
//		}


	}



	//remove all instances of that key
	public void remove(int key) {
		this.delete(key);
	}


	public void remove(int key, int pageIndex) {
		ArrayList<Integer> l = super.search(key);
		if (l == null) {
			return;
		}
		for(int i = 0; i<l.size();i++){
			if (l.get(i) == pageIndex) {
				l.remove(i);
				break;
			}
		}
		if (l.isEmpty()){
			remove(key);
		}


	}
}

class DoubleArrayBTree extends BTree<Double, ArrayList<Integer>> {

	public void insert(double key, int value) {
		ArrayList<Integer> l = super.search(key);
		if (l == null) {
			l = new ArrayList<>();
			l.add(value);
			super.insert(key, l);
		} else {
			l.add(value);
		}
	}

	public void update(Double key, Double newKey, int pageIndex) {
		ArrayList<Integer> l = super.search(key);
		if (l == null) {
			return;
		}
		this.remove(key, pageIndex);
		this.insert(newKey,pageIndex);
//		ArrayList<Integer> n = super.search(newKey);
//		if (n == null) {
//			n = new ArrayList<>();
//			n.add(pageIndex);
//			super.insert(newKey	, n);
//		} else {
//			n.add(pageIndex);
//		}


	}

	public void remove(double key) {
		this.delete(key);
	}


	public void remove(Double key, int pageIndex) {
		ArrayList<Integer> l = super.search(key);
		if (l == null) {
			return;
		}
		for(int i = 0; i<l.size();i++){
			if (l.get(i) == pageIndex) {
				l.remove(i);
				break;
			}
		}
		if (l.isEmpty()){
			remove(key);
		}
	}
}

class StringArrayBTree extends BTree<String, ArrayList<Integer>> {

	public void insert(String key, int value) {
		ArrayList<Integer> l = super.search(key);
		if (l == null) {
			l = new ArrayList<>();
			l.add(value);;
			super.insert(key, l);
		} else {
			l.add(value);;
		}
	}
	public void update(String key, String newKey, int pageIndex) {
		ArrayList<Integer> l = super.search(key);
		if (l == null) {
			return;
		}
		this.remove(key, pageIndex);
		this.insert(newKey,pageIndex);
//		ArrayList<Integer> n = super.search(newKey);
//		if (n == null) {
//			n = new ArrayList<>();
//			n.add(pageIndex);
//			super.insert(newKey	, n);
//		} else {
//			n.add(pageIndex);
//		}


	}

	public void remove(String key) {
		this.delete(key);
	}


	public void remove(String key, int pageIndex) {
		ArrayList<Integer> l = super.search(key);
		if (l == null) {
			return;
		}
		for(int i = 0; i<l.size();i++){
			if (l.get(i) == pageIndex) {
				l.remove(i);
				break;
			}
		}
		if (l.isEmpty()){
			remove(key);
		}
	}
}