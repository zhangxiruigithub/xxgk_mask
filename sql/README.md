本文件夹是信息公开申请系统的数据库初始化文件
数据库：达梦
模式：无指定，默认系统的currentSchema
执行步骤：
-- 第一步：建表前先查参数
SELECT PARA_VALUE FROM V$DM_INI WHERE PARA_NAME='LENGTH_IN_CHAR';
- 返回 1 → 跑`01` →`02` →`03` →`04` ， 不执行 ALTER 脚本
- 返回 0 → 跑`01` →`02` ，然后执行 ALTER 脚本，再跑`03` →`04`