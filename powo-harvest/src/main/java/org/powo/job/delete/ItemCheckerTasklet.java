package org.powo.job.delete;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.step.StepContribution;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.infrastructure.repeat.RepeatStatus;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.ResultSetExtractor;

import java.sql.ResultSetMetaData;


public class ItemCheckerTasklet implements Tasklet{

	private static Logger logger = LoggerFactory.getLogger(ItemCheckerTasklet.class);

	private JdbcOperations jdbcTemplate;


	private String resource_id;


	public void setresource_id(String resource_id){
		this.resource_id = resource_id;
	}

	public void setJdbcTemplate(JdbcOperations jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}


	private Map<String, List<String>> GetTablesContainingIdColumn() throws SQLException{ //done
		var columntablemap = new HashMap<String, List<String>>();
		var dbsql = "select database()";

		var databasename = jdbcTemplate.query(dbsql, new ResultSetExtractor<String>() {
			@Override
			public String extractData(ResultSet rs) throws SQLException, DataAccessException {
				// TODO Auto-generated method stub
				return rs.next() ? rs.getString("database()") : null;

			}		
		});

		if (databasename == null) {
			throw new SQLException("Could not find current database name");
		}
		logger.debug("Database name is currently" + databasename);
		var tablesql = "select TABLE_NAME from information_schema.tables where table_schema = '" + databasename + "'" ;
		var tablelist = jdbcTemplate.queryForList(tablesql, String.class);
		for(var table : tablelist){
			logger.debug("Table name is currently" + table);
			var columnsql = "select *  from " + table + " where 1=0";
			var md = jdbcTemplate.query(columnsql, new ResultSetExtractor<ResultSetMetaData>() {

				@Override
				public ResultSetMetaData extractData(ResultSet results) throws SQLException, DataAccessException {
					var md = results.getMetaData();
					return md;
				}

							});
				if (md == null) {
					throw new SQLException("Could not read columns for table " + table);
				}

				for (int i=1; i<=md.getColumnCount(); i++){
				var columnname = md.getColumnLabel(i);
				if(columnname.endsWith("_id")){
					logger.debug("Column name is currently" + columnname);
					if(columntablemap.containsKey(columnname)){
						logger.debug("adding column name");
						var tableMapList = columntablemap.get(columnname);
						tableMapList.add(table);
						columntablemap.put(columnname, tableMapList);

					}else{
						var tableMapList = new ArrayList<String>();
						tableMapList.add(table);
						columntablemap.put(columnname, tableMapList);
					}
				}
			}
		}

		return columntablemap;
	}



	private List<Long> getIdsFromTable(String tablename, Long lastId){
		var sql = "SELECT id FROM " + tablename + " WHERE resource_id = " + resource_id
				+ " AND id > " + lastId + " ORDER BY id LIMIT 1000";
		var idList =  jdbcTemplate.queryForList(sql, Long.class);
		return idList;

	}

	private void checkTablesforId(String tablename, String row_id,
			Map<String, List<String>> columnTableMap) throws ResourceIsNotDeletableException{
		var column_id = tablename + "_id";
		var tableMapList = columnTableMap.get(column_id);
		if(tableMapList == null){
			return;
		}
		for(var table : tableMapList){
			if(isReferencedByOtherResource(table, column_id, row_id)){
				checkBlockingResource(table, column_id, row_id, columnTableMap);
			}
		}
	}

	private boolean isReferencedByOtherResource(String table, String columnId, String rowId){
		var sql = "SELECT id FROM " + table + " WHERE " + columnId + " = " + rowId
				+ " AND resource_id != " + resource_id + " LIMIT 1";
		var selectedId = jdbcTemplate.queryForList(sql, String.class);
		return !selectedId.isEmpty();
	}

	private void checkBlockingResource(String table, String columnId, String rowId,
			Map<String, List<String>> columnTableMap) throws ResourceIsNotDeletableException{
		var tablesWithResourceId = columnTableMap.get("resource_id");
		if(!tablesWithResourceId.contains(table)){
			return;
		}
		var resourcesql = "SELECT resource_id FROM " + table + " WHERE " + columnId + " = " + rowId
				+ " AND resource_id != " + resource_id + " LIMIT 1";
		var blockingResourceId = jdbcTemplate.queryForList(resourcesql, String.class);
		if(blockingResourceId.isEmpty()){
			logger.debug("Resource not deleteable due to null resource_id");
			throw new ResourceIsNotDeletableException("Due to null resource_id");
		}
		logger.debug("Blocking resource id is" + blockingResourceId.get(0));
		var resourcenamesql = "SELECT title from resource where id = " + blockingResourceId.get(0);
		var blockingResourceName = jdbcTemplate.queryForList(resourcenamesql, String.class);
		if(!blockingResourceName.isEmpty()){
			logger.debug("Delete " + blockingResourceName.get(0) + " first");
			throw new ResourceIsNotDeletableException("Delete " + blockingResourceName.get(0) + " first");
		}
		throw new ResourceIsNotDeletableException("Delete resource with id " + blockingResourceId.get(0) + " first");
	}


	@Override
	public RepeatStatus execute(StepContribution contribution, ChunkContext chunkcontext) throws Exception {
		this.resource_id = (String) chunkcontext.getStepContext().getStepExecution()
				.getJobExecution().getJobParameters().getString("resource_id");

		var columnTableMap = GetTablesContainingIdColumn();
		var tablesWithResource = columnTableMap.get("resource_id");
		//reorder so taxon comes first, helps attempt to fail quickly
		if(tablesWithResource.contains("taxon")){
			tablesWithResource.remove("taxon");
			tablesWithResource.add(0, "taxon");
		}

		for(var table : tablesWithResource){	
			var lastId = Long.valueOf(0L);
			logger.debug("table with resouce_id is " + table );

			var idList = getIdsFromTable(table, lastId);
			while(idList != null && !idList.isEmpty()){
				logger.debug("Last Id Checked is" + lastId.toString());	
				lastId = idList.get(idList.size() -1);
				idList = getIdsFromTable(table, lastId);
				for(var id : idList){
					checkTablesforId(table, id.toString(), columnTableMap);
				}
			}
		}
		return null; // marks the step as complete in spring batch
	}
}










