-- Sibling reports now fill this column (always NULL until now): it must name a real case.
ALTER TABLE missing_person_report
    ADD CONSTRAINT fk_report_sibling_of_case
    FOREIGN KEY (sibling_of_case) REFERENCES reunification_case (case_id);
