# 官方依据（仅语义，非实际气候数据）
浏览核对：2027-01-02。
1. ECMWF/Copernicus ERA5-Land data documentation: https://confluence.ecmwf.int/spaces/CKB/pages/140385202/ERA5-Land%2Bdata%2Bdocumentation —— MODA月平均日均，以预报每天最后24步累计生成，积累变量按每天单位表达；水文为m水当量/day。MNTH按小时日均另有语义；不能混用。表3定义sro param8、ssro param9、ro param205、e param182、tp param228。
2. ECMWF official Parameter DB runoff param205 https://codes.ecmwf.int/grib/param-db/205 —— total runoff包括surface/subsurface，变量表示积累水深，格点平均不等单点观测。
3. ECMWF official Parameter DB evaporation param182 https://codes.ecmwf.int/grib/param-db/?id=182 —— 垂直正向定义使负值为蒸发、正为凝结。仅审符号，不再次扣入净sro。
4. CDS dataset https://cds.climate.copernicus.eu/datasets/reanalysis-era5-land-monthly-means?tab=overview，DOI https://doi.org/10.24381/cds.68d2bb30，许可CC-BY-4.0（官方STAC https://cds.climate.copernicus.eu/stac-browser/collections/reanalysis-era5-land-monthly-means）。重分析为模式和观测结合，不是每格现场观测、不是MC物理比例。
5. CDS官方API access说明 https://cds.climate.copernicus.eu/en/how-to-api —— 注册登陆、个人token、下载前手工同意具体数据集条款。公开网页/许可与匿名文件可下载不是同一命题。当前没有经过合法取数的实际日均sro三地区原文件，不能生成真实数值。未读取credential、未注册账号、未提交第三方数据请求。
6. 官方积累量换算 https://confluence.ecmwf.int/pages/viewpage.action?pageId=197702797 —— MODA每日尺度积分整月用实际月份天数；不同product_type/变量的通用裸数值不能冒认。 
