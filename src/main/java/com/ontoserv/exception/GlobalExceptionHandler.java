package com.ontoserv.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidation(MethodArgumentNotValidException ex) {
        var problem = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        problem.setTitle("Validation Failed");
        problem.setDetail("One or more fields are invalid");
        problem.setProperty("errors", ex.getFieldErrors().stream()
                .map(fe -> Map.of("field", fe.getField(), "message", fe.getDefaultMessage()))
                .collect(Collectors.toList()));
        return ResponseEntity.badRequest().body(problem);
    }

    @ExceptionHandler(PropertyNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleNotFound(PropertyNotFoundException ex) {
        var problem = ProblemDetail.forStatus(HttpStatus.NOT_FOUND);
        problem.setTitle("Property Not Found");
        problem.setDetail(ex.getMessage());
        problem.setProperty("propertyId", ex.getPropertyId());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem);
    }

    @ExceptionHandler(DuplicatePropertyException.class)
    public ResponseEntity<ProblemDetail> handleConflict(DuplicatePropertyException ex) {
        var problem = ProblemDetail.forStatus(HttpStatus.CONFLICT);
        problem.setTitle("Duplicate Property");
        problem.setDetail(ex.getMessage());
        problem.setProperty("propertyId", ex.getPropertyId());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(problem);
    }

    @ExceptionHandler(PropertyReferencedException.class)
    public ResponseEntity<ProblemDetail> handlePropertyReferenced(PropertyReferencedException ex) {
        var problem = ProblemDetail.forStatus(HttpStatus.CONFLICT);
        problem.setTitle("Property Referenced");
        problem.setDetail(ex.getMessage());
        problem.setProperty("propertyId", ex.getPropertyId());
        problem.setProperty("refCount", ex.getRefCount());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(problem);
    }

    @ExceptionHandler(InterfaceNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleInterfaceNotFound(InterfaceNotFoundException ex) {
        var problem = ProblemDetail.forStatus(HttpStatus.NOT_FOUND);
        problem.setTitle("Interface Not Found");
        problem.setDetail(ex.getMessage());
        problem.setProperty("interfaceId", ex.getInterfaceId());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem);
    }

    @ExceptionHandler(DuplicateInterfaceException.class)
    public ResponseEntity<ProblemDetail> handleInterfaceConflict(DuplicateInterfaceException ex) {
        var problem = ProblemDetail.forStatus(HttpStatus.CONFLICT);
        problem.setTitle("Duplicate Interface");
        problem.setDetail(ex.getMessage());
        problem.setProperty("interfaceId", ex.getInterfaceId());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(problem);
    }

    @ExceptionHandler(InterfaceReferencedException.class)
    public ResponseEntity<ProblemDetail> handleInterfaceReferenced(InterfaceReferencedException ex) {
        var problem = ProblemDetail.forStatus(HttpStatus.CONFLICT);
        problem.setTitle("Interface Referenced");
        problem.setDetail(ex.getMessage());
        problem.setProperty("interfaceId", ex.getInterfaceId());
        problem.setProperty("refCount", ex.getRefCount());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(problem);
    }

    @ExceptionHandler(ObjectTypeNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleObjectTypeNotFound(ObjectTypeNotFoundException ex) {
        var problem = ProblemDetail.forStatus(HttpStatus.NOT_FOUND);
        problem.setTitle("ObjectType Not Found");
        problem.setDetail(ex.getMessage());
        problem.setProperty("objectTypeId", ex.getObjectTypeId());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem);
    }

    @ExceptionHandler(DuplicateObjectTypeException.class)
    public ResponseEntity<ProblemDetail> handleObjectTypeConflict(DuplicateObjectTypeException ex) {
        var problem = ProblemDetail.forStatus(HttpStatus.CONFLICT);
        problem.setTitle("Duplicate ObjectType");
        problem.setDetail(ex.getMessage());
        problem.setProperty("objectTypeId", ex.getObjectTypeId());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(problem);
    }

    @ExceptionHandler(LinkTypeNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleLinkTypeNotFound(LinkTypeNotFoundException ex) {
        var problem = ProblemDetail.forStatus(HttpStatus.NOT_FOUND);
        problem.setTitle("LinkType Not Found");
        problem.setDetail(ex.getMessage());
        problem.setProperty("linkTypeId", ex.getLinkTypeId());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem);
    }

    @ExceptionHandler(DuplicateLinkTypeException.class)
    public ResponseEntity<ProblemDetail> handleLinkTypeConflict(DuplicateLinkTypeException ex) {
        var problem = ProblemDetail.forStatus(HttpStatus.CONFLICT);
        problem.setTitle("Duplicate LinkType");
        problem.setDetail(ex.getMessage());
        problem.setProperty("linkTypeId", ex.getLinkTypeId());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(problem);
    }

    @ExceptionHandler(ActionTypeNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleActionTypeNotFound(ActionTypeNotFoundException ex) {
        var problem = ProblemDetail.forStatus(HttpStatus.NOT_FOUND);
        problem.setTitle("ActionType Not Found");
        problem.setDetail(ex.getMessage());
        problem.setProperty("actionTypeId", ex.getActionTypeId());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem);
    }

    @ExceptionHandler(DuplicateActionTypeException.class)
    public ResponseEntity<ProblemDetail> handleActionTypeConflict(DuplicateActionTypeException ex) {
        var problem = ProblemDetail.forStatus(HttpStatus.CONFLICT);
        problem.setTitle("Duplicate ActionType");
        problem.setDetail(ex.getMessage());
        problem.setProperty("actionTypeId", ex.getActionTypeId());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(problem);
    }

    @ExceptionHandler(ObjectTypeReferencedException.class)
    public ResponseEntity<ProblemDetail> handleObjectTypeReferenced(ObjectTypeReferencedException ex) {
        var problem = ProblemDetail.forStatus(HttpStatus.CONFLICT);
        problem.setTitle("ObjectType Referenced");
        problem.setDetail(ex.getMessage());
        problem.setProperty("objectTypeId", ex.getObjectTypeId());
        problem.setProperty("referencingLinkTypeIds", ex.getLinkTypeIds());
        problem.setProperty("referencingActionTypeIds", ex.getActionTypeIds());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(problem);
    }

    @ExceptionHandler(OntologyNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleOntologyNotFound(OntologyNotFoundException ex) {
        var problem = ProblemDetail.forStatus(HttpStatus.NOT_FOUND);
        problem.setTitle("Ontology Not Found");
        problem.setDetail(ex.getMessage());
        problem.setProperty("ontologyId", ex.getOntologyId());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem);
    }

    @ExceptionHandler(DuplicateOntologyException.class)
    public ResponseEntity<ProblemDetail> handleOntologyConflict(DuplicateOntologyException ex) {
        var problem = ProblemDetail.forStatus(HttpStatus.CONFLICT);
        problem.setTitle("Duplicate Ontology");
        problem.setDetail(ex.getMessage());
        problem.setProperty("ontologyId", ex.getOntologyId());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(problem);
    }

    @ExceptionHandler(OntologyBranchNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleOntologyBranchNotFound(OntologyBranchNotFoundException ex) {
        var problem = ProblemDetail.forStatus(HttpStatus.NOT_FOUND);
        problem.setTitle("Ontology Branch Not Found");
        problem.setDetail(ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem);
    }

    @ExceptionHandler(DuplicateOntologyBranchException.class)
    public ResponseEntity<ProblemDetail> handleOntologyBranchConflict(DuplicateOntologyBranchException ex) {
        var problem = ProblemDetail.forStatus(HttpStatus.CONFLICT);
        problem.setTitle("Duplicate Ontology Branch");
        problem.setDetail(ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(problem);
    }

    @ExceptionHandler(SnapshotNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleSnapshotNotFound(SnapshotNotFoundException ex) {
        var problem = ProblemDetail.forStatus(HttpStatus.NOT_FOUND);
        problem.setTitle("Snapshot Not Found");
        problem.setDetail(ex.getMessage());
        problem.setProperty("snapshotId", ex.getSnapshotId());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem);
    }

    @ExceptionHandler(MergeProposalNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleMergeProposalNotFound(MergeProposalNotFoundException ex) {
        var problem = ProblemDetail.forStatus(HttpStatus.NOT_FOUND);
        problem.setTitle("Merge Proposal Not Found");
        problem.setDetail(ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ProblemDetail> handleIllegalArgument(IllegalArgumentException ex) {
        var problem = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        problem.setTitle("Invalid Argument");
        problem.setDetail(ex.getMessage());
        return ResponseEntity.badRequest().body(problem);
    }
}
