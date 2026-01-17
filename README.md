# B+ Tree Indexed Database Engine

## Overview
This project implements a **mini database engine** in Java. The system supports basic database
functionalities including table creation, tuple insertion, deletion, update, and selection, with
support for **B+ Tree indexing** to optimize query performance where applicable.

The project focuses on low-level database concepts such as disk-based storage, paging,
serialization, indexing, and query execution logic.

## Supported Features
- Creating tables with a defined clustering key
- Inserting tuples into tables
- Updating existing tuples
- Deleting tuples based on conditions
- Selecting tuples using conditional expressions
- Linear search over tables
- B+ Tree index creation and usage
- Persistent storage of tables, pages, and indices on disk

## Storage Model
- Each table is stored as multiple **pages on disk**
- Each page has a fixed maximum number of rows
- Pages are serialized and loaded **on demand**
- Empty pages are removed automatically
- Tables are always sorted by the clustering key

## Metadata Management
- All table metadata is stored in a single `metadata.csv` file
- Metadata includes:
  - Table name
  - Column names and data types
  - Clustering key information
  - Index information
- Metadata is used to:
  - Validate input data types
  - Determine index availability during query execution

## Indexing
- Supports **B+ Tree indices**
- Indices can be created on demand
- Existing indices are updated on insert, delete, and update operations
- Indices are stored on disk and reloaded when the application starts
- Index usage reduces search space when applicable

## Query Processing
- If no index exists, queries are executed using linear search
- If an index exists on any queried column, it is used to optimize the search
- Remaining conditions are evaluated using in-memory filtering

## Main API
The database engine is accessed through the `DBApp` class, which exposes the following methods:

```java
void init()

void createTable(String tableName,
                 String clusteringKey,
                 Hashtable<String,String> columnTypes)

void createIndex(String tableName,
                 String columnName,
                 String indexName)

void insertIntoTable(String tableName,
                     Hashtable<String,Object> columnValues)

void updateTable(String tableName,
                 String clusteringKeyValue,
                 Hashtable<String,Object> columnValues)

void deleteFromTable(String tableName,
                     Hashtable<String,Object> columnValues)

Iterator selectFromTable(SQLTerm[] terms,
                         String[] operators)
```

## Configuration
- The system uses a configuration file `DBApp.config`
- Key configuration:
  - `MaximumRowsCountinPage`: defines the maximum number of rows per page

## Technologies Used
- Java
- Object Serialization
- File-based storage
- B+ Tree data structure

## How to Run
1. Open the project in a Java IDE (IntelliJ, Eclipse, or NetBeans)
2. Ensure the configuration file is correctly placed in the resources directory
3. Run the application and interact with the database engine through the `DBApp` API

## Academic Context
Developed for:
CSEN604 – Database II  
German University in Cairo  
Faculty of Media Engineering and Technology


