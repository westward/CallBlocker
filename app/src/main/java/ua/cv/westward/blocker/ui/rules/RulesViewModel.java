package ua.cv.westward.blocker.ui.rules;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.Completable;
import ua.cv.westward.blocker.R;
import ua.cv.westward.blocker.model.entity.RuleEntity;
import ua.cv.westward.blocker.model.ui.UIEvent;
import ua.cv.westward.blocker.persistence.repository.RuleRepository;
import ua.cv.westward.blocker.ui.base.BaseViewModel;
import ua.cv.westward.blocker.utils.RxUtils;

@HiltViewModel
public class RulesViewModel extends BaseViewModel<RulesState, RulesState.Builder> {

    private final RuleRepository repository;

    @Inject
    public RulesViewModel( @NonNull RuleRepository repository ) {
        this.repository = repository;
    }

    @Override
    protected RulesState.Builder buildInitialState() {
        return new RulesState.Builder();
    }

    @NonNull
    @Override
    protected String getTag() {
        return "Rules";
    }

    public LiveData<List<RuleEntity>> getRules( int type ) {
        return repository.getRules( type );
    }

    @Override
    protected Completable handleUIEvent( @NonNull UIEvent uiEvent ) {
        final int id = uiEvent.getId();
        if( id == R.id.action_add_number ) {
            final RuleEntity rule = uiEvent.getPayload( RuleEntity.class );
            //noinspection DataFlowIssue
            return repository.addRule( rule )
                .compose( RxUtils.applyCompletableSchedulers() )
                .doOnComplete( () -> setState( stateBuilder()
                    .popupMessage( makePopupMessage( rule.type == RuleEntity.TYPE_BLACKLIST ? R.string.number_blocked : R.string.number_whitelisted, rule.phoneNumber ))
                    .build() ));
        }
        else if( id == R.id.action_delete_number ) {
            final RuleEntity rule = uiEvent.getPayload( RuleEntity.class );
            //noinspection DataFlowIssue
            return repository.deleteRule( rule )
                .compose( RxUtils.applyCompletableSchedulers() )
                .doOnComplete( () -> setState( stateBuilder()
                    .popupMessage( makePopupMessage( R.string.number_removed, rule.phoneNumber )
                        .setActionText( getString( R.string.undo ) )
                        .setActionCallback( () -> post( R.id.action_undelete_number, rule )))
                    .build() ));
        }
        else if( id == R.id.action_update_number ) {
            final RuleEntity rule = uiEvent.getPayload( RuleEntity.class );
            return repository.updateRule( rule )
                .compose( RxUtils.applyCompletableSchedulers() )
                .doOnComplete( () -> setState( stateBuilder()
                    .popupMessage( makePopupMessage( R.string.rules_updated ))
                    .build() ));
        }
        else if( id == R.id.action_undelete_number ) {
            final RuleEntity rule = uiEvent.getPayload( RuleEntity.class );
            return repository.addRule( rule )
                .compose( RxUtils.applyCompletableSchedulers() );
        }
        return Completable.complete();
    }
}
